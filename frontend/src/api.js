const BASE = 'http://localhost:8080'

export async function searchRecipes(q, signal) {
  const res = await fetch(`${BASE}/api/recipes/search?q=${encodeURIComponent(q)}`, { signal })
  if (!res.ok) throw new Error('Search failed')
  return res.json()
}

export async function getRecipe(title) {
  const res = await fetch(`${BASE}/api/recipe?title=${encodeURIComponent(title)}`)
  if (!res.ok) throw new Error('Recipe not found')
  return res.json()
}

export async function searchIngredients(q, signal) {
  const res = await fetch(`${BASE}/api/ingredients/search?q=${encodeURIComponent(q)}`, { signal })
  if (!res.ok) throw new Error('Search failed')
  return res.json()
}

export async function getIngredient(name) {
  const res = await fetch(`${BASE}/api/ingredient?name=${encodeURIComponent(name)}`)
  if (!res.ok) throw new Error('Ingredient not found')
  return res.json()
}
