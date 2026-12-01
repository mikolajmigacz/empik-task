import { apiGet } from './http'
import type { CategoryTreeNode, EffectiveAttribute } from './categories.types'

export type { CategoryTreeNode, EffectiveAttribute } from './categories.types'

export function fetchCategoryTree(): Promise<CategoryTreeNode[]> {
  return apiGet<CategoryTreeNode[]>('/api/categories/tree')
}

export function fetchEffectiveAttributes(categoryId: string): Promise<EffectiveAttribute[]> {
  return apiGet<EffectiveAttribute[]>(`/api/categories/${categoryId}/effective-attributes`)
}

export function flattenCategoryOptions(
  nodes: CategoryTreeNode[],
  depth = 0,
): { id: string; label: string }[] {
  const rows: { id: string; label: string }[] = []
  for (const node of nodes) {
    const indent = depth > 0 ? `${'—'.repeat(depth)} ` : ''
    rows.push({ id: node.id, label: `${indent}${node.name}` })
    rows.push(...flattenCategoryOptions(node.children, depth + 1))
  }
  return rows
}

export function firstRootCategoryId(nodes: CategoryTreeNode[]): string | undefined {
  return nodes[0]?.id
}
