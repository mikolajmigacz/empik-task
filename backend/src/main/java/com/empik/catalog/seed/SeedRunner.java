package com.empik.catalog.seed;


import com.empik.catalog.category.domain.AttributeType;
import com.empik.catalog.product.domain.Assignment;
import com.empik.catalog.category.domain.AttributeDefinition;
import com.empik.catalog.product.domain.AttributeValue;
import com.empik.catalog.product.domain.EavRow;
import com.empik.catalog.product.domain.Product;
import com.empik.catalog.product.domain.ProductCommand;
import com.empik.catalog.product.domain.ProductStatus;
import com.empik.catalog.product.infrastructure.ProductAttributeRepository;
import com.empik.catalog.product.infrastructure.ProductRepository;
import com.empik.catalog.category.application.CategoryService;
import com.empik.catalog.product.domain.Completeness;
import com.empik.catalog.product.application.ProductService;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@Profile("seed")
public class SeedRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SeedRunner.class);
    private static final int MAX_DEPTH = 6;
    private static final int FLUSH_EVERY = 1000;

    private record Cat(UUID id, UUID parentId, String name, String path, String pathLabel, int depth) {
    }

    private record Pool(UUID dictionaryId, List<UUID> valueIds) {
    }

    private final SeedProperties properties;
    private final JdbcTemplate jdbc;
    private final ProductService productService;
    private final CategoryService categoryService;
    private final Completeness completeness;
    private final ProductRepository productRepo;
    private final ProductAttributeRepository attributeRepo;
    private final TransactionTemplate tx;
    private final ConfigurableApplicationContext context;

    private final Map<UUID, Pool> poolByDictionaryId = new HashMap<>();
    private final Map<UUID, UUID> dictionaryIdByValueId = new HashMap<>();

    public SeedRunner(
            SeedProperties properties,
            JdbcTemplate jdbc,
            ProductService productService,
            CategoryService categoryService,
            Completeness completeness,
            ProductRepository productRepo,
            ProductAttributeRepository attributeRepo,
            PlatformTransactionManager transactionManager,
            ConfigurableApplicationContext context) {
        this.properties = properties;
        this.jdbc = jdbc;
        this.productService = productService;
        this.categoryService = categoryService;
        this.completeness = completeness;
        this.productRepo = productRepo;
        this.attributeRepo = attributeRepo;
        this.tx = new TransactionTemplate(transactionManager);
        this.context = context;
    }

    @Override
    public void run(ApplicationArguments args) {
        int exitCode = 0;
        try {
            seed(properties.effective());
        } catch (Exception e) {
            log.error("Seed failed", e);
            exitCode = 1;
        }
        final int code = exitCode;
        System.exit(SpringApplication.exit(context, () -> code));
    }

    private void seed(SeedProperties cfg) {
        long started = System.currentTimeMillis();
        log.info("Seeding mode={} products={} categories={} attributes={} dictValues={}",
                cfg.mode(), cfg.products(), cfg.categories(), cfg.attributes(), cfg.dictionaryValues());
        if (cfg.wipe()) {
            wipe();
        }
        List<Cat> categories = insertCategories(cfg.categories());
        Map<String, Pool> pools = insertDictionaries(cfg.dictionaryValues());
        insertAttributeDefinitions(cfg.attributes(), categories, pools);
        int created = insertProducts(cfg, categories);
        auditActiveComplete();
        log.info("Seed finished in {} ms: {} categories, {} products",
                System.currentTimeMillis() - started, categories.size(), created);
    }

    private void wipe() {
        for (String table : List.of("bulk_job_item", "bulk_job", "product_attribute_value", "product",
                "attribute_definition", "dictionary_value", "dictionary", "category")) {
            jdbc.update("DELETE FROM " + table);
        }
    }

    private List<Cat> insertCategories(int target) {
        List<Cat> tree = buildTree(Math.max(target, 1));
        jdbc.batchUpdate(
                "INSERT INTO category (id, parent_id, name, path, path_label) VALUES (?, ?, ?, ?, ?)",
                tree,
                500,
                (ps, c) -> {
                    ps.setObject(1, c.id());
                    ps.setObject(2, c.parentId());
                    ps.setString(3, c.name());
                    ps.setString(4, c.path());
                    ps.setString(5, c.pathLabel());
                });
        return tree;
    }

    private static List<Cat> buildTree(int target) {
        Cat root = new Cat(UUID.randomUUID(), null, "Katalog", "/katalog", "Katalog", 1);
        List<Cat> result = new ArrayList<>(List.of(root));
        Map<String, Cat> byKey = new HashMap<>();

        for (List<String> segments : SeedData.CATEGORY_PATHS) {
            Cat parent = root;
            StringBuilder key = new StringBuilder();
            for (String segment : segments) {
                key.append('/').append(SeedData.slug(segment));
                Cat existing = byKey.get(key.toString());
                if (existing == null) {
                    if (result.size() >= target) {
                        break;
                    }
                    existing = new Cat(UUID.randomUUID(), parent.id(), segment,
                            parent.path() + "/" + SeedData.slug(segment), parent.pathLabel() + " / " + segment,
                            parent.depth() + 1);
                    byKey.put(key.toString(), existing);
                    result.add(existing);
                }
                parent = existing;
            }
        }

        List<Cat> parents = new ArrayList<>(result.stream().filter(c -> c.depth() < MAX_DEPTH).toList());
        for (int i = 0; result.size() < target && !parents.isEmpty(); i++) {
            Cat parent = parents.get(i % parents.size());
            String base = SeedData.EXTRA_LEAF_NAMES.get(i % SeedData.EXTRA_LEAF_NAMES.size());
            String name = i < SeedData.EXTRA_LEAF_NAMES.size()
                    ? base
                    : base + " " + (i / SeedData.EXTRA_LEAF_NAMES.size() + 1);
            Cat child = new Cat(UUID.randomUUID(), parent.id(), name,
                    parent.path() + "/" + SeedData.slug(name) + "-" + i, parent.pathLabel() + " / " + name,
                    parent.depth() + 1);
            result.add(child);
            if (child.depth() < MAX_DEPTH) {
                parents.add(child);
            }
        }
        return result;
    }

    private Map<String, Pool> insertDictionaries(int totalValues) {
        int publishers = totalValues * 45 / 100;
        int authors = totalValues * 35 / 100;
        int remaining = totalValues - publishers - authors;
        int languages = Math.max(SeedData.LANGUAGES.size(), remaining / 4);
        int colors = Math.max(SeedData.COLORS.size(), remaining / 4);
        int sizes = Math.max(SeedData.SIZES.size(), remaining / 4);
        int brands = Math.max(SeedData.BRANDS.size(), remaining - languages - colors - sizes);

        Map<String, Pool> pools = new LinkedHashMap<>();
        pools.put("publishers", insertDictionary("Wydawnictwa", SeedData.PUBLISHERS, publishers));
        pools.put("authors", insertDictionary("Autorzy", SeedData.AUTHORS, authors));
        pools.put("languages", insertDictionary("Języki", SeedData.LANGUAGES, languages));
        pools.put("colors", insertDictionary("Kolory", SeedData.COLORS, colors));
        pools.put("sizes", insertDictionary("Rozmiary", SeedData.SIZES, sizes));
        pools.put("brands", insertDictionary("Marki", SeedData.BRANDS, brands));
        return pools;
    }

    private Pool insertDictionary(String name, List<String> labels, int count) {
        UUID dictionaryId = UUID.randomUUID();
        jdbc.update("INSERT INTO dictionary (id, name) VALUES (?, ?)", dictionaryId, name);
        List<UUID> ids = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            UUID id = UUID.randomUUID();
            ids.add(id);
            dictionaryIdByValueId.put(id, dictionaryId);
        }
        jdbc.batchUpdate(
                "INSERT INTO dictionary_value (id, dictionary_id, value) VALUES (?, ?, ?)",
                java.util.stream.IntStream.range(0, count).boxed().toList(),
                1000,
                (ps, i) -> {
                    ps.setObject(1, ids.get(i));
                    ps.setObject(2, dictionaryId);
                    ps.setString(3, SeedData.label(labels, i));
                });
        Pool pool = new Pool(dictionaryId, ids);
        poolByDictionaryId.put(dictionaryId, pool);
        return pool;
    }

    private void insertAttributeDefinitions(int target, List<Cat> categories, Map<String, Pool> pools) {
        Cat root = categories.get(0);
        UUID books = ownerNamed(categories, "Książki", root);
        UUID music = ownerNamed(categories, "Muzyka", ownerNamed(categories, "Film", root));
        UUID stationery = ownerNamed(categories, "Papeteria", ownerNamed(categories, "Multimedia", root));
        UUID sizeOwner = ownerNamed(categories, "Papeteria", ownerNamed(categories, "Gry", root));
        UUID games = ownerNamed(categories, "Gry", root);
        UUID rootId = root.id();

        List<AttributeDefinition> defs = new ArrayList<>();
        // publisher = shared dict attr used by list filter demos
        defs.add(def(rootId, "title", "Tytuł / nazwa", AttributeType.TEXT, true, false, null));
        defs.add(def(rootId, "publisher", "Wydawnictwo", AttributeType.DICTIONARY, true, false, pools.get("publishers")));
        defs.add(def(books, "author", "Autor", AttributeType.DICTIONARY, true, true, pools.get("authors")));
        defs.add(def(books, "page_count", "Liczba stron", AttributeType.NUMBER, false, false, null));
        defs.add(def(books, "language", "Język", AttributeType.DICTIONARY, false, false, pools.get("languages")));
        defs.add(def(books, "hardcover", "Twarda okładka", AttributeType.BOOLEAN, false, false, null));
        defs.add(def(books, "subtitle", "Podtytuł", AttributeType.TEXT, false, false, null));
        defs.add(def(books, "series", "Seria", AttributeType.TEXT, false, false, null));
        defs.add(def(music, "brand", "Marka / wytwórnia", AttributeType.DICTIONARY, false, false, pools.get("brands")));
        defs.add(def(stationery, "color", "Kolor", AttributeType.DICTIONARY, false, false, pools.get("colors")));
        defs.add(def(sizeOwner, "size", "Rozmiar", AttributeType.DICTIONARY, false, false, pools.get("sizes")));
        defs.add(def(games, "age_rating", "PEGI / wiek", AttributeType.NUMBER, false, false, null));
        defs.add(def(rootId, "description", "Opis", AttributeType.TEXT, false, false, null));
        defs.add(def(rootId, "year", "Rok wydania", AttributeType.NUMBER, false, false, null));

        record Extra(String code, String name, AttributeType type) {
        }
        List<Extra> extras = List.of(
                new Extra("isbn_note", "Uwagi ISBN", AttributeType.TEXT),
                new Extra("translator", "Tłumacz", AttributeType.TEXT),
                new Extra("illustrator", "Ilustrator", AttributeType.TEXT),
                new Extra("weight_g", "Waga (g)", AttributeType.NUMBER),
                new Extra("signed", "Egzemplarz sygnowany", AttributeType.BOOLEAN),
                new Extra("limited", "Edycja limitowana", AttributeType.BOOLEAN),
                new Extra("bundle", "Zestaw", AttributeType.BOOLEAN),
                new Extra("duration_min", "Czas trwania (min)", AttributeType.NUMBER),
                new Extra("tracks", "Liczba utworów", AttributeType.NUMBER),
                new Extra("players_min", "Min. graczy", AttributeType.NUMBER),
                new Extra("material", "Materiał", AttributeType.TEXT),
                new Extra("warranty_months", "Gwarancja (mies.)", AttributeType.NUMBER));
        List<Cat> nonRoot = categories.size() > 1 ? categories.subList(1, categories.size()) : categories;
        for (int i = 0; defs.size() < target; i++) {
            Extra e = extras.get(i % extras.size());
            boolean first = i < extras.size();
            defs.add(def(
                    nonRoot.get(i % nonRoot.size()).id(),
                    first ? e.code() : e.code() + "_" + i, // codes are unique catalog-wide => unique per ancestry
                    first ? e.name() : e.name() + " " + (i / extras.size() + 1),
                    e.type(), false, false, null));
        }

        Set<String> codes = new HashSet<>();
        defs.forEach(d -> {
            if (!codes.add(d.code())) {
                throw new IllegalStateException("Duplicate seed attribute code: " + d.code());
            }
        });
        jdbc.batchUpdate("""
                INSERT INTO attribute_definition
                  (id, owner_category_id, code, name, type, required, multi_value, dictionary_id)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """, defs, 500, (ps, d) -> {
            ps.setObject(1, d.id());
            ps.setObject(2, d.ownerCategoryId());
            ps.setString(3, d.code());
            ps.setString(4, d.name());
            ps.setString(5, d.type().name());
            ps.setBoolean(6, d.required());
            ps.setBoolean(7, d.multiValue());
            ps.setObject(8, d.dictionaryId());
        });
    }

    private static AttributeDefinition def(
            UUID owner, String code, String name, AttributeType type, boolean required, boolean multi, Pool pool) {
        return new AttributeDefinition(
                UUID.randomUUID(), owner, code, name, type, required, multi, pool == null ? null : pool.dictionaryId());
    }

    private static UUID ownerNamed(List<Cat> categories, String name, Cat fallback) {
        return ownerNamed(categories, name, fallback.id());
    }

    private static UUID ownerNamed(List<Cat> categories, String name, UUID fallback) {
        return categories.stream()
                .filter(c -> c.name().equalsIgnoreCase(name))
                .map(Cat::id)
                .findFirst()
                .orElse(fallback);
    }

    private int insertProducts(SeedProperties cfg, List<Cat> categories) {
        Set<UUID> parentIds = new HashSet<>();
        categories.forEach(c -> {
            if (c.parentId() != null) {
                parentIds.add(c.parentId());
            }
        });
        List<Cat> leaves = categories.stream().filter(c -> !parentIds.contains(c.id())).toList();
        if (leaves.isEmpty()) {
            leaves = categories;
        }
        Map<UUID, List<AttributeDefinition>> effectiveCache = new HashMap<>();
        int activePercent = (int) Math.round(cfg.activeRatio() * 100);
        Instant now = Instant.now();
        boolean demo = properties.isDemo();

        List<Product> productBatch = new ArrayList<>();
        List<EavRow> rowBatch = new ArrayList<>();
        for (int i = 0; i < cfg.products(); i++) {
            Cat category = leaves.get(i % leaves.size());
            List<AttributeDefinition> effective =
                    effectiveCache.computeIfAbsent(category.id(), categoryService::effectiveAttributes);
            boolean wantActive = i % 100 < activePercent;
            String name = SeedData.productName(i, category.pathLabel());
            List<Assignment> assignments = assignments(effective, wantActive, cfg.avgValuesPerProduct(), i, name);
            String ean = "2" + String.format("%012d", i);

            if (demo) {
                ProductStatus status = wantActive ? ProductStatus.ACTIVE : ProductStatus.DRAFT;
                productService.create(new ProductCommand(ean, name, category.id(), status, assignments, null));
                continue;
            }

            Map<UUID, List<AttributeValue>> valuesByDef = new HashMap<>();
            assignments.forEach(a -> valuesByDef.put(a.attributeDefinitionId(), a.values()));
            Completeness.Result result = completeness.evaluate(effective, valuesByDef, dictionaryIdByValueId);
            if (wantActive && !result.isComplete()) {
                throw new IllegalStateException(
                        "Seed refuse incomplete ACTIVE ean=" + ean + " missing=" + result.missingCodes());
            }
            ProductStatus status = wantActive ? ProductStatus.ACTIVE : ProductStatus.DRAFT;
            UUID id = UUID.randomUUID();
            productBatch.add(new Product(id, ean, name, category.id(), status,
                    now.minusSeconds(cfg.products() - i), 0, category.pathLabel(), result.filled(), result.total()));
            for (Assignment a : assignments) {
                a.values().forEach(v -> rowBatch.add(EavRow.of(id, a.attributeDefinitionId(), v)));
            }
            if (productBatch.size() >= FLUSH_EVERY) {
                flush(productBatch, rowBatch);
            }
            if ((i + 1) % 10_000 == 0) {
                log.info("Seeded {} / {} products", i + 1, cfg.products());
            }
        }
        flush(productBatch, rowBatch);
        return cfg.products();
    }

    private void flush(List<Product> products, List<EavRow> rows) {
        if (products.isEmpty()) {
            return;
        }
        tx.executeWithoutResult(status -> {
            productRepo.insertAll(products);
            attributeRepo.insertRows(rows);
        });
        products.clear();
        rows.clear();
    }

    private List<Assignment> assignments(
            List<AttributeDefinition> effective, boolean complete, int targetValues, int index, String name) {
        List<AttributeDefinition> required = effective.stream().filter(AttributeDefinition::required).toList();
        List<AttributeDefinition> optional = effective.stream().filter(d -> !d.required()).toList();
        List<AttributeDefinition> chosen = new ArrayList<>();
        if (complete) {
            chosen.addAll(required);
            chosen.addAll(optional.stream().limit(Math.max(targetValues - required.size(), 0)).toList());
        } else {
            required.stream().skip(1).limit(1).forEach(chosen::add);
            optional.stream().limit(1).forEach(chosen::add);
        }
        return chosen.stream()
                .map(d -> new Assignment(d.id(), List.of(sampleValue(d, index, name))))
                .toList();
    }

    private AttributeValue sampleValue(AttributeDefinition def, int i, String productName) {
        return switch (def.type()) {
            case TEXT -> new AttributeValue.Text(
                    def.code().equals("title") ? productName : SeedData.textBlurb(i, def.code().split("_")[0]));
            case NUMBER -> new AttributeValue.Number(BigDecimal.valueOf(numberFor(def.code(), i)));
            case BOOLEAN -> new AttributeValue.Bool(i % 2 == 0);
            case DICTIONARY -> {
                List<UUID> pool = poolByDictionaryId.get(def.dictionaryId()).valueIds();
                yield new AttributeValue.Dictionary(pool.get(i % pool.size()));
            }
        };
    }

    private static long numberFor(String code, int i) {
        if (code.startsWith("page_count")) {
            return 120 + i % 680;
        }
        if (code.startsWith("year")) {
            return 1995 + i % 30;
        }
        if (code.startsWith("age_rating")) {
            return new long[] {3, 7, 12, 16, 18}[i % 5];
        }
        if (code.startsWith("weight")) {
            return 80 + i % 900;
        }
        if (code.startsWith("duration")) {
            return 40 + i % 140;
        }
        if (code.startsWith("tracks")) {
            return 8 + i % 20;
        }
        if (code.startsWith("players")) {
            return 1 + i % 6;
        }
        if (code.startsWith("warranty")) {
            return 12L * (1 + i % 3);
        }
        return i % 10_000;
    }

    private void auditActiveComplete() {
        Long bad = jdbc.queryForObject(
                "SELECT count(*) FROM product WHERE status = 'ACTIVE' AND completeness_filled < completeness_total",
                Long.class);
        if (bad != null && bad != 0) {
            throw new IllegalStateException("Seed audit failed: " + bad + " ACTIVE product(s) are incomplete");
        }
    }
}
