<template>
  <section class="ingredient-detail">

    <div class="detail-header">
      <div class="detail-header-left">
        <span class="tag">Ingredient</span>
        <h2 class="detail-title">{{ ingredient.name }}</h2>
      </div>
      <span v-if="ingredient.found" class="alt-count">{{ ingredient.alternatives.length }} alternatives</span>
    </div>

    <div class="detail-body">

      <!-- Model box -->
      <div class="model-box">
        <IngredientModel v-if="modelPath" :model-path="modelPath" :width="160" :height="160" />
        <span v-else class="model-placeholder">No model</span>
      </div>

      <!-- Alternatives table -->
      <div class="alts-panel">
        <span class="corner tl"></span>
        <span class="corner tr"></span>
        <span class="corner bl"></span>
        <span class="corner br"></span>

        <p v-if="!ingredient.found" class="panel-empty">Not in database</p>
        <p v-else-if="!ingredient.alternatives.length" class="panel-empty">No alternatives found</p>

        <template v-else>
          <div class="alts-header">
            <span class="col-name">Ingredient</span>
            <span class="col-shared">Shared flavour<br>molecules</span>
            <span class="col-carbon">Carbon<br>footprint</span>
          </div>
          <ul class="alts-list">
            <li v-for="alt in ingredient.alternatives" :key="alt.name" class="alt-row">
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
      </div>

    </div>

  </section>
</template>

<script setup>
import { computed } from 'vue'
import IngredientModel from './IngredientModel.vue'
import { getIngredientModel } from '../ingredientModels.js'

const props = defineProps({ ingredient: { type: Object, required: true } })

const modelPath = computed(() => getIngredientModel(props.ingredient.name))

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
/* ── Header ── */
.detail-header {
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

.detail-header-left {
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

.detail-title {
  font-size: 1.05rem;
  font-weight: 600;
  color: var(--n800);
  letter-spacing: -0.31px;
}

.alt-count {
  font-size: 0.78rem;
  color: var(--n500);
  letter-spacing: -0.31px;
  flex-shrink: 0;
}

/* ── Two-column body ── */
.detail-body {
  display: grid;
  grid-template-columns: 200px 1fr;
  gap: 12px;
  align-items: start;
}

/* ── Model box ── */
.model-box {
  background: #fff;
  border: 2px solid var(--n900);
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 200px;
  padding: 12px;
}

.model-placeholder {
  font-size: 0.75rem;
  color: var(--n400);
}

/* ── Panel ── */
.alts-panel {
  position: relative;
  background: #fff;
  border: 2px solid var(--n900);
  border-radius: 6px;
  min-height: 200px;
  overflow: hidden;
}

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
  width: 110px;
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
  width: 90px;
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
  font-size: 0.85rem;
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
  width: 110px;
  text-align: right;
  padding-right: 12px;
  font-variant-numeric: tabular-nums;
}

.carbon {
  font-size: 0.72rem;
  font-weight: 500;
  padding: 3px 8px;
  border-radius: 4px;
  width: 90px;
  text-align: center;
  font-variant-numeric: tabular-nums;
  letter-spacing: -0.31px;
}

.c-low     { background: #dcfce7; color: #15803d; }
.c-mid     { background: #fef9c3; color: #a16207; }
.c-high    { background: #fee2e2; color: #dc2626; }
.c-unknown { background: var(--surface-2); color: var(--n400); }
</style>
