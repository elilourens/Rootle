import pandas as pd

recipes = pd.read_csv('01_Recipe_Details.csv')
ingredients = pd.read_csv('02_Ingredients.csv')
aliases = pd.read_csv('04_Recipe-Ingredients_Aliases.csv')

# Drop the duplicate column from aliases before merging
aliases = aliases.drop(columns=['Aliased Ingredient Name'])

# Now merge cleanly
recipe_ingredients = (
    aliases
    .merge(recipes, on='Recipe ID')
    .merge(ingredients, on='Entity ID')
)

recipe_map = (
    recipe_ingredients
    .groupby('Title')['Aliased Ingredient Name']
    .apply(lambda x: list(set(x)))  # set() removes duplicates
    .to_dict()
)
pd.DataFrame([
    {'Title': title, 'Ingredients': ', '.join(ings)}
    for title, ings in recipe_map.items()
]).to_csv('recipe_map.csv', index=False)
print("Saved to recipe_map.csv")


