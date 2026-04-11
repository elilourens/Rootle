<template>
  <section class="recipe">

    <div class="recipe-header">
      <div class="recipe-header-left">
        <span class="tag">Recipe</span>
        <h2 class="recipe-title">{{ recipe.title }}</h2>
      </div>
      <span class="ingredient-count">{{ recipe.ingredients.length }} ingredients</span>
    </div>

    <div class="layout">

      <!-- Left: ingredient list -->
      <div class="ingredient-list">
        <div class="list-label">Ingredients</div>
        <button
          v-for="(ing, i) in recipe.ingredients"
          :key="ing.name"
          :class="['ing-btn', { active: selected?.name === ing.name }]"
          @click="selected = ing"
        >
          <span class="ing-num">{{ String(i + 1).padStart(3, '0') }}</span>
          <span class="ing-name">{{ ing.name }}</span>
          <span class="ing-meta">{{ ing.found ? (ing.alternatives?.length ?? 0) : '—' }}</span>
        </button>
      </div>

      <!-- Right: alternatives panel -->
      <div class="alts-panel">
        <!-- Corner brackets -->
        <span class="corner tl"></span>
        <span class="corner tr"></span>
        <span class="corner bl"></span>
        <span class="corner br"></span>

        <div v-if="!selected" class="placeholder">
          <div class="reticle">
            <div class="ret-h"></div>
            <div class="ret-v"></div>
            <div class="ret-c"></div>
          </div>
          <p>Select an ingredient</p>
        </div>

        <template v-else>
          <div class="panel-header">
            <span class="tag">Alt</span>
            <h3 class="panel-title">{{ selected.name }}</h3>
          </div>

          <div v-if="selectedModelPath" class="model-preview">
            <IngredientModel :model-path="selectedModelPath" :width="80" :height="80" />
          </div>

          <p v-if="!selected.found" class="panel-empty">Not in database</p>
          <p v-else-if="!selected.alternatives?.length" class="panel-empty">No alternatives found</p>

          <template v-else>
            <div class="alts-header">
              <span class="col-name">Ingredient</span>
              <span class="col-shared">Shared flavour<br>molecules</span>
              <span class="col-carbon">Carbon<br>footprint</span>
            </div>
            <ul class="alts-list">
              <li v-for="alt in selected.alternatives" :key="alt.name" class="alt-row">
                <div class="alt-left">
                  <span class="alt-name">{{ alt.name }}</span>
                  <span v-if="alt.isNus" class="nus-badge">NUS</span>
                </div>
                <div class="alt-right">
                  <span class="shared">{{ alt.sharedMolecules }}</span>
                  <span class="carbon" :class="carbonClass(alt.carbon)">{{ formatCarbon(alt.carbon) }}</span>
                </div>
              </li>
            </ul>
          </template>
        </template>
      </div>

    </div>
  </section>
</template>

<script setup>
import { ref, computed } from 'vue'
import IngredientModel from './IngredientModel.vue'
import { getIngredientModel } from '../ingredientModels.js'

defineProps({ recipe: { type: Object, required: true } })

const selected = ref(null)

const selectedModelPath = computed(() => getIngredientModel(selected.value?.name))

function formatCarbon(v) {
  if (v < 0) return '—'
  return v.toFixed(2) + ' kg'
}

function carbonClass(v) {
  if (v < 0)   return 'c-unknown'
  if (v < 1.5) return 'c-low'
  if (v < 5)   return 'c-mid'
  return 'c-high'
}
</script>

<style scoped>
/* ── Recipe header ── */
.recipe-header {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 12px;
  background: #fff;
  border: 2px solid var(--n900);
  border-radius: 10px;
  padding: 10px 16px;
}

.recipe-header-left {
  display: flex;
  align-items: baseline;
  gap: 12px;
}

.tag {
  font-size: 0.62rem;
  font-weight: 600;
  letter-spacing: 0.1em;
  text-transform: uppercase;
  color: var(--n500);
  border: 1px solid var(--n300);
  padding: 2px 8px;
  border-radius: 3px;
  flex-shrink: 0;
}

.recipe-title {
  font-size: 1.05rem;
  font-weight: 600;
  color: var(--n800);
  letter-spacing: -0.31px;
}

.ingredient-count {
  font-size: 0.78rem;
  color: var(--n500);
  letter-spacing: -0.31px;
  flex-shrink: 0;
}

/* ── Two-pane layout ── */
.layout {
  display: grid;
  grid-template-columns: 200px 1fr;
  gap: 12px;
  align-items: start;
}

/* ── Ingredient list ── */
.list-label {
  font-size: 0.68rem;
  font-weight: 500;
  color: var(--n500);
  letter-spacing: 0.04em;
  margin-bottom: 6px;
  background: #fff;
  border: 2px solid var(--n900);
  border-radius: 6px;
  padding: 5px 10px;
}

.ingredient-list {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.ing-btn {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
  background: #fff;
  border: 2px solid var(--n900);
  border-radius: 5px;
  padding: 5px 10px;
  cursor: pointer;
  text-align: left;
  font-family: inherit;
  letter-spacing: -0.31px;
  transition: background 0.12s;
  color: var(--n800);
}

.ing-btn:hover {
  background: var(--surface-2);
}

.ing-btn.active {
  background: var(--n800);
  border-color: var(--n800);
}

.ing-btn.active .ing-num,
.ing-btn.active .ing-name,
.ing-btn.active .ing-meta {
  color: #ffffff;
}

.ing-num {
  font-size: 0.62rem;
  font-weight: 600;
  color: var(--n400);
  flex-shrink: 0;
  font-variant-numeric: tabular-nums;
}

.ing-name {
  font-size: 0.82rem;
  font-weight: 400;
  color: var(--n800);
  flex: 1;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.ing-meta {
  font-size: 0.68rem;
  color: var(--n400);
  flex-shrink: 0;
}

/* ── Alternatives panel ── */
.alts-panel {
  position: relative;
  background: #fff;
  border: 2px solid var(--n900);
  border-radius: 6px;
  min-height: 160px;
  overflow: hidden;
}

/* Corner bracket decorations */
.corner {
  position: absolute;
  width: 10px;
  height: 10px;
  border-color: var(--n700);
  border-style: solid;
  z-index: 1;
}
.corner.tl { top: -1px;    left: -1px;  border-width: 1.5px 0 0 1.5px; }
.corner.tr { top: -1px;    right: -1px; border-width: 1.5px 1.5px 0 0; }
.corner.bl { bottom: -1px; left: -1px;  border-width: 0 0 1.5px 1.5px; }
.corner.br { bottom: -1px; right: -1px; border-width: 0 1.5px 1.5px 0; }

.placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 16px;
  min-height: 160px;
  color: var(--n400);
  font-size: 0.78rem;
  letter-spacing: -0.31px;
}

.reticle {
  position: relative;
  width: 40px;
  height: 40px;
}
.ret-h { position: absolute; top: 50%; left: 0; right: 0; height: 1px; background: var(--n300); transform: translateY(-50%); }
.ret-v { position: absolute; left: 50%; top: 0; bottom: 0; width: 1px; background: var(--n300); transform: translateX(-50%); }
.ret-c { position: absolute; inset: 8px; border-radius: 50%; border: 1px solid var(--n300); }

.panel-header {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 14px;
  border-bottom: 1px solid var(--n200);
}

.panel-title {
  font-size: 0.95rem;
  font-weight: 600;
  color: var(--n800);
  letter-spacing: -0.31px;
}

.model-preview {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 4px 0;
  border-bottom: 1px solid var(--n200);
  background: var(--surface-2);
}

.panel-empty {
  padding: 24px 18px;
  font-size: 0.82rem;
  color: var(--n500);
  letter-spacing: -0.31px;
}

/* ── Table ── */
.alts-header {
  display: flex;
  align-items: flex-end;
  padding: 6px 14px;
  border-bottom: 1px solid var(--n200);
  background: var(--surface-2);
}

.col-name {
  flex: 1;
  font-size: 0.62rem;
  font-weight: 600;
  color: var(--n500);
  letter-spacing: 0.04em;
  text-transform: uppercase;
  line-height: 1.5;
}

.col-shared {
  font-size: 0.62rem;
  font-weight: 600;
  color: var(--n500);
  letter-spacing: 0.04em;
  text-transform: uppercase;
  line-height: 1.5;
  flex-shrink: 0;
  width: 130px;
  text-align: right;
  padding-right: 12px;
}

.col-carbon {
  font-size: 0.62rem;
  font-weight: 600;
  color: var(--n500);
  letter-spacing: 0.04em;
  text-transform: uppercase;
  line-height: 1.5;
  flex-shrink: 0;
  width: 100px;
  text-align: center;
}

.alts-list { list-style: none; }

.alt-row {
  display: flex;
  align-items: center;
  padding: 7px 14px;
  border-bottom: 1px solid var(--n200);
  gap: 12px;
}
.alt-row:last-child { border-bottom: none; }

.alt-left {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
  min-width: 0;
}

.alt-name {
  font-size: 0.88rem;
  color: var(--n800);
  letter-spacing: -0.31px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.nus-badge {
  font-size: 0.6rem;
  font-weight: 600;
  letter-spacing: 0.08em;
  padding: 2px 6px;
  border-radius: 3px;
  border: 1px solid #bbf7d0;
  color: #166534;
  background: #f0fdf4;
  flex-shrink: 0;
}

.alt-right {
  display: flex;
  align-items: center;
  flex-shrink: 0;
}

.shared {
  font-size: 0.78rem;
  color: var(--n500);
  width: 130px;
  text-align: right;
  padding-right: 12px;
  font-variant-numeric: tabular-nums;
}

.carbon {
  font-size: 0.72rem;
  font-weight: 500;
  padding: 3px 8px;
  border-radius: 4px;
  width: 100px;
  text-align: center;
  font-variant-numeric: tabular-nums;
  letter-spacing: -0.31px;
}

.c-low     { background: #dcfce7; color: #15803d; }
.c-mid     { background: #fef9c3; color: #a16207; }
.c-high    { background: #fee2e2; color: #dc2626; }
.c-unknown { background: var(--surface-2); color: var(--n400); }
</style>
