export type ShoppingPeriod = 'week' | 'month'

export type ShoppingItem = {
  key: string
  foodId: number
  name: string
  grams: number
  portions?: number
  portionLabel?: string
  portionText: string
}
