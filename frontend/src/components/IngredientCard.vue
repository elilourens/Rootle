<template>
  <div class="card">
    <div class="card-header" @click="expanded = !expanded">
      <div class="card-name">{{ ingredient.name }}</div>
      <div class="card-meta">
        <span v-if="!ingredient.found" class="badge unknown">no data</span>
        <span v-else class="alt-count">{{ ingredient.alternatives?.length ?? 0 }} alternatives</span>
        <svg class="chevron" :class="{ rotated: expanded }" viewBox="0 0 16 16" fill="none">
          <path d="M4 6l4 4 4-4" stroke="currentColor" stroke-width="1.6" stroke-linecap="round" stroke-linejoin="round"/>
        </svg>
      </div>
    </div>

    <div v-if="expanded && modelPath" class="model-preview">
      <IngredientModel :model-path="modelPath" :width="110" :height="110" />
    </div>

    <ul v-if="expanded && ingredient.found && ingredient.alternatives?.length" class="alts">
      <li v-for="alt in ingredient.alternatives" :key="alt.name" class="alt">
        <div class="alt-name">
          {{ alt.name }}
          <span v-if="alt.isNus" class="badge nus" title="Novel/sustainable source">NUS</span>
        </div>
        <div class="alt-stats">
          <span class="shared" title="Shared flavour molecules">
            {{ alt.sharedMolecules }} shared
          </span>
          <span class="carbon" :class="carbonClass(alt.carbon)" title="kg CO₂eq per kg">
            {{ formatCarbon(alt.carbon) }}
          </span>
        </div>
      </li>
      <li v-if="!ingredient.alternatives?.length" class="no-alts">No alternatives found</li>
    </ul>

    <p v-if="expanded && !ingredient.found" class="no-alts">
      This ingredient isn't in the database yet.
    </p>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import IngredientModel from './IngredientModel.vue'
import { getIngredientModel } from '../ingredientModels.js'

const props = defineProps({
  ingredient: { type: Object, required: true }
})

const expanded = ref(false)

const modelPath = computed(() => getIngredientModel(props.ingredient.name))

function formatCarbon(v) {
  if (v < 0) return '—'
  return v.toFixed(2) + ' kg CO₂'
}

function carbonClass(v) {
  if (v < 0)   return 'carbon-unknown'
  if (v < 1.5) return 'carbon-low'
  if (v < 5)   return 'carbon-mid'
  return 'carbon-high'
}
</script>

<style scoped>
.card {
  background: #fff;
  border: 2px solid var(--n900);
  border-radius: 10px;
  overflow: hidden;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  cursor: pointer;
  user-select: none;
}

.card-name {
  font-weight: 600;
  font-size: 0.95rem;
  color: #111;
}

.card-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.alt-count {
  font-size: 0.78rem;
  color: #888;
}

.chevron {
  width: 16px;
  height: 16px;
  color: #aaa;
  transition: transform 0.2s;
}
.chevron.rotated { transform: rotate(180deg); }

.model-preview {
  display: flex;
  justify-content: center;
  align-items: center;
  padding: 8px 0 4px;
  border-top: 1px solid #f0f0f0;
  background: #fcfcfc;
}

.alts {
  list-style: none;
  border-top: 1px solid #f0f0f0;
}

.alt {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  border-bottom: 1px solid #f6f6f6;
  gap: 8px;
}
.alt:last-child { border-bottom: none; }

.alt-name {
  font-size: 0.88rem;
  color: #222;
  display: flex;
  align-items: center;
  gap: 6px;
}

.alt-stats {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-shrink: 0;
}

.shared {
  font-size: 0.75rem;
  color: #aaa;
}

.carbon {
  font-size: 0.75rem;
  font-weight: 500;
  padding: 2px 6px;
  border-radius: 4px;
}

.carbon-low     { background: #d8f3dc; color: #1b4332; }
.carbon-mid     { background: #fff3cd; color: #856404; }
.carbon-high    { background: #ffe0de; color: #7f1d1d; }
.carbon-unknown { background: #f0f0f0; color: #888; }

.badge {
  font-size: 0.68rem;
  font-weight: 600;
  padding: 2px 6px;
  border-radius: 4px;
  letter-spacing: 0.02em;
}

.badge.nus     { background: #e0f2f1; color: #00695c; }
.badge.unknown { background: #f0f0f0; color: #888; }

.no-alts {
  padding: 12px 16px;
  font-size: 0.85rem;
  color: #aaa;
}
</style>
