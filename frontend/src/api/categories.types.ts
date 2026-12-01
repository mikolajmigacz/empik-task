export type CategoryTreeNode = {
  id: string
  parentId: string | null
  name: string
  path: string
  pathLabel: string
  children: CategoryTreeNode[]
}

export type EffectiveAttribute = {
  id: string
  code: string
  name: string
  type: 'TEXT' | 'NUMBER' | 'BOOLEAN' | 'DICTIONARY'
  required: boolean
  multiValue: boolean
  dictionaryId: string | null
  ownerCategoryId: string
}
