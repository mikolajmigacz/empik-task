package com.empik.catalog.seed;

import java.util.List;
import java.util.Locale;

final class SeedData {

    private SeedData() {
    }

    static final List<List<String>> CATEGORY_PATHS = List.of(
            List.of("Książki"),
            List.of("Książki", "Literatura"),
            List.of("Książki", "Literatura", "Kryminał"),
            List.of("Książki", "Literatura", "Kryminał", "Nordycki"),
            List.of("Książki", "Literatura", "Kryminał", "Polski"),
            List.of("Książki", "Literatura", "Romans"),
            List.of("Książki", "Literatura", "Romans", "Historyczny"),
            List.of("Książki", "Literatura", "Fantastyka"),
            List.of("Książki", "Literatura", "Fantastyka", "Science fiction"),
            List.of("Książki", "Literatura", "Fantastyka", "Fantasy"),
            List.of("Książki", "Literatura", "Horror"),
            List.of("Książki", "Literatura", "Powieść obyczajowa"),
            List.of("Książki", "Literatura", "Klasyka"),
            List.of("Książki", "Literatura", "Young Adult"),
            List.of("Książki", "Literatura faktu"),
            List.of("Książki", "Literatura faktu", "Biografie"),
            List.of("Książki", "Literatura faktu", "Historia"),
            List.of("Książki", "Literatura faktu", "Reportaż"),
            List.of("Książki", "Literatura faktu", "Popularnonaukowa"),
            List.of("Książki", "Dla dzieci"),
            List.of("Książki", "Dla dzieci", "Bajki"),
            List.of("Książki", "Dla dzieci", "Edukacyjne"),
            List.of("Książki", "Komiks i manga"),
            List.of("Książki", "Komiks i manga", "Manga"),
            List.of("Książki", "Komiks i manga", "Superbohaterowie"),
            List.of("Książki", "Poradniki"),
            List.of("Książki", "Poradniki", "Kuchnia"),
            List.of("Książki", "Poradniki", "Biznes"),
            List.of("Książki", "Poradniki", "Zdrowie"),
            List.of("Książki", "Podręczniki"),
            List.of("Książki", "Podręczniki", "Języki obce"),
            List.of("Muzyka"),
            List.of("Muzyka", "CD"),
            List.of("Muzyka", "CD", "Pop"),
            List.of("Muzyka", "CD", "Rock"),
            List.of("Muzyka", "Vinyl"),
            List.of("Film"),
            List.of("Film", "DVD i Blu-ray"),
            List.of("Film", "DVD i Blu-ray", "Kino polskie"),
            List.of("Film", "DVD i Blu-ray", "Seriale"),
            List.of("Gry"),
            List.of("Gry", "Gry PC"),
            List.of("Gry", "Konsole"),
            List.of("Gry", "Konsole", "PlayStation"),
            List.of("Gry", "Planszowe"),
            List.of("Papeteria"),
            List.of("Papeteria", "Notesy"),
            List.of("Papeteria", "Długopisy"),
            List.of("Multimedia"),
            List.of("Multimedia", "Słuchawki"),
            List.of("Multimedia", "Akcesoria"));

    static final List<String> EXTRA_LEAF_NAMES = List.of(
            "Nowości", "Bestsellery", "Promocje", "Premiera tygodnia", "Serie wydawnicze",
            "Tłumaczenia", "Literatura obca", "Audiobooki", "E-booki", "Kolekcje",
            "Boxy prezentowe", "Limitowane", "Thriller psychologiczny", "Noir", "Cozy mystery",
            "True crime", "Memoir", "Publicystyka", "Eseje", "Podróże",
            "Jazz", "Hip-hop", "Elektronika", "Soundtrack", "Indie",
            "Dokument", "Animacja", "Familijne", "Dramat", "Switch",
            "Xbox", "Retro", "Party games", "Strategiczne", "Kalendarze",
            "Zakładki", "Lampki do czytania", "Gadżety");

    static final List<String> PUBLISHERS = List.of(
            "Znak", "W.A.B.", "Agora", "Prószyński i S-ka", "Czarne", "Literackie", "Sonia Draga", "Albatros",
            "Świat Książki", "Rebis", "Zysk i S-ka", "Muza", "Bellona", "PWN", "Nowa Era", "Wilga", "Egmont",
            "Jaguar", "Mag", "Fabryka Słów", "Powergraph", "SQN", "Insignis", "Otwarte", "Krytyka Polityczna",
            "Czytelnik", "Iskry", "Nasza Księgarnia", "Media Rodzina", "HarperCollins Polska",
            "Penguin Random House", "Uroboros", "Vesper", "Amalion", "Ossolineum", "Universitas");

    static final List<String> AUTHORS = List.of(
            "Olga Tokarczuk", "Szczepan Twardoch", "Remigiusz Mróz", "Katarzyna Bonda", "Zygmunt Miłoszewski",
            "Jakub Żulczyk", "Andrzej Sapkowski", "J.K. Rowling", "Stephen King", "Agatha Christie",
            "Haruki Murakami", "Elena Ferrante", "George R.R. Martin", "Brandon Sanderson", "Sally Rooney",
            "Fredrik Backman", "Jo Nesbø", "Lee Child", "Margaret Atwood", "Wisława Szymborska",
            "Stanisław Lem", "Ryszard Kapuściński", "Mariusz Szczygieł", "Wojciech Chmielarz",
            "Katarzyna Grochola", "Marta Kisiel", "Jakub Małecki", "Marcin Mortka");

    static final List<String> LANGUAGES = List.of(
            "polski", "angielski", "niemiecki", "francuski", "hiszpański", "włoski", "ukraiński", "czeski",
            "szwedzki", "norweski", "japoński", "koreański");

    static final List<String> COLORS = List.of(
            "czarny", "biały", "czerwony", "granatowy", "zielony", "żółty", "różowy", "szary", "beżowy",
            "fioletowy", "pomarańczowy", "turkusowy", "złoty", "srebrny");

    static final List<String> SIZES = List.of(
            "XS", "S", "M", "L", "XL", "XXL", "A5", "A4", "A6", "uniwersalny", "kieszonkowy", "duży format", "box",
            "standard");

    static final List<String> BRANDS = List.of(
            "Sony", "Samsung", "Apple", "Logitech", "Razer", "Nintendo", "Microsoft", "Moleskine", "Stabilo",
            "Pilot", "Parker", "Lamy", "Empik Go", "Storytel");

    private static final List<String> REAL_BOOK_TITLES = List.of(
            "Kasacja", "Zaginięcie", "Ziarno prawdy", "Gniew", "Przypadek Nathalie", "Behawiorysta", "Rodzina Borgiów",
            "Dom nocy i mgły", "Księgi Jakubowe", "Bieguni", "Chłopki", "Wiedźmin: Ostatnie życzenie",
            "Morderstwo w Orient Expressie", "Dziewczyna z pociągu", "Pachnidło", "Mężczyźni, którzy nienawidzą kobiet");

    private static final List<String> TITLE_PREFIXES = List.of(
            "Cień", "Światło", "Ostatni", "Pierwszy", "Zaginiony", "Sekret", "Dom", "Miasto", "Noc", "Dzień", "Głos",
            "List", "Klucz", "Most", "Ogród", "Zima", "Lato", "Pamięć", "Cisza", "Burza", "Droga", "Wyspa", "Korona");

    private static final List<String> TITLE_SUFFIXES = List.of(
            "północy", "południa", "Wisły", "Warszawy", "kruków", "wilków", "ogrodów", "czasu", "śniegu", "ognia",
            "wody", "kamienia", "szkła", "żelaza", "papieru", "prawdy", "kłamstwa", "nadziei", "przeszłości");

    private static final List<String> MEDIA_TITLES = List.of(
            "Complete Hits", "Live in Warsaw", "Greatest Collection", "Original Soundtrack", "Anniversary Edition",
            "Deluxe Remaster", "Box Set", "Director's Cut", "Season One", "Ultimate Edition", "Acoustic Sessions");

    private static final List<String> GAME_TITLES = List.of(
            "Quest of Legends", "City Builders", "Space Colony", "Dungeon Runners", "Farm Valley", "Racing Pro",
            "Puzzle Kingdom", "Battle Arena", "Mystery Manor", "Island Survival", "Chess Masters", "Party Night");

    static String label(List<String> pool, int index) {
        String base = pool.get(index % pool.size());
        return index < pool.size() ? base : base + " (" + (index / pool.size() + 1) + ")";
    }

    static String productName(int i, String categoryPathLabel) {
        String lower = categoryPathLabel.toLowerCase(Locale.ROOT);
        if (lower.contains("muzyka") || lower.contains("vinyl") || lower.contains("cd")) {
            return MEDIA_TITLES.get(i % MEDIA_TITLES.size()) + " — vol. " + (i % 40 + 1);
        }
        if (lower.contains("film") || lower.contains("blu-ray") || lower.contains("seriale")) {
            return MEDIA_TITLES.get(i % MEDIA_TITLES.size()) + " (" + (2000 + i % 25) + ")";
        }
        if (lower.contains("gry") || lower.contains("playstation") || lower.contains("plansz")) {
            return GAME_TITLES.get(i % GAME_TITLES.size()) + " " + (i % 12 + 1);
        }
        if (lower.contains("papeter") || lower.contains("notes") || lower.contains("długopis")) {
            return BRANDS.get(i % BRANDS.size()) + " " + SIZES.get(i % SIZES.size()) + " — "
                    + COLORS.get(i % COLORS.size());
        }
        if (lower.contains("multimedia") || lower.contains("słuchawk")) {
            return BRANDS.get(i % BRANDS.size()) + " " + COLORS.get(i % COLORS.size()) + " " + (i % 50 + 1);
        }
        if (i % 3 == 0) {
            return REAL_BOOK_TITLES.get((i / 3) % REAL_BOOK_TITLES.size());
        }
        return TITLE_PREFIXES.get(i % TITLE_PREFIXES.size()) + " " + TITLE_SUFFIXES.get((i / 3) % TITLE_SUFFIXES.size());
    }

    static String textBlurb(int i, String code) {
        return switch (code) {
            case "subtitle" -> "wydanie " + (i % 5 + 1);
            case "series" -> "Seria " + TITLE_PREFIXES.get(i % TITLE_PREFIXES.size());
            case "description" -> "Opis katalogowy pozycji nr " + (i + 1) + ".";
            default -> "Wartość dla " + code + " (#" + (i + 1) + ")";
        };
    }

    static String slug(String name) {
        String s = name.toLowerCase(Locale.ROOT)
                .replace('ł', 'l').replace('ą', 'a').replace('ę', 'e').replace('ś', 's').replace('ć', 'c')
                .replace('ź', 'z').replace('ż', 'z').replace('ó', 'o').replace('ń', 'n')
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        return s.isEmpty() ? "cat" : s;
    }
}
