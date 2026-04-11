<template>
  <div class="search-wrap">
    <div class="search-box" :class="{ focused, open: open && suggestions.length }">
      <svg class="search-icon" viewBox="0 0 20 20" fill="none">
        <circle cx="8.5" cy="8.5" r="5.5" stroke="currentColor" stroke-width="1.5"/>
        <path d="M13 13l3.5 3.5" stroke="currentColor" stroke-width="1.5" stroke-linecap="round"/>
      </svg>
      <input
        ref="input"
        v-model="query"
        type="text"
        :placeholder="placeholder"
        autocomplete="off"
        @focus="focused = true"
        @blur="onBlur"
        @input="onInput"
        @keydown.down.prevent="moveCursor(1)"
        @keydown.up.prevent="moveCursor(-1)"
        @keydown.enter.prevent="confirmCursor"
        @keydown.escape="close"
      />
      <button v-if="query" class="clear-btn" @mousedown.prevent="clearQuery">✕</button>
    </div>

    <ul v-if="open && suggestions.length" class="dropdown" role="listbox">
      <li
        v-for="(s, i) in suggestions"
        :key="s"
        :class="{ active: i === cursor }"
        role="option"
        @mousedown.prevent="select(s)"
        @mousemove="cursor = i"
      >
        <span v-html="highlight(s)" />
      </li>
    </ul>

    <p v-if="open && !suggestions.length && !searching && query.length > 1" class="no-results">
      {{ searchError || 'No meals found' }}
    </p>
  </div>
</template>

<script setup>
import { ref } from 'vue'

const props = defineProps({
  searchFn:    { type: Function, required: true },
  placeholder: { type: String,   default: 'Search…' },
})

const emit = defineEmits(['select'])

const query       = ref('')
const suggestions = ref([])
const cursor      = ref(-1)
const focused     = ref(false)
const open        = ref(false)
const searching   = ref(false)
const searchError = ref(null)

let debounceTimer   = null
let abortController = null

function onInput() {
  cursor.value = -1
  clearTimeout(debounceTimer)
  if (query.value.length < 2) {
    suggestions.value = []
    searchError.value = null
    open.value = false
    return
  }
  debounceTimer = setTimeout(fetchSuggestions, 150)
}

async function fetchSuggestions() {
  if (abortController) abortController.abort()
  abortController = new AbortController()
  searching.value   = true
  searchError.value = null
  try {
    suggestions.value = await props.searchFn(query.value, abortController.signal)
    open.value = true
  } catch (e) {
    if (e.name === 'AbortError') return
    suggestions.value = []
    searchError.value = 'Could not reach server'
    open.value = true
  } finally {
    searching.value = false
  }
}

function moveCursor(dir) {
  if (!open.value || !suggestions.value.length) return
  cursor.value = (cursor.value + dir + suggestions.value.length) % suggestions.value.length
}

function confirmCursor() {
  if (cursor.value >= 0 && suggestions.value[cursor.value]) {
    select(suggestions.value[cursor.value])
  }
}

function select(title) {
  query.value       = title
  open.value        = false
  suggestions.value = []
  emit('select', title)
}

function clearQuery() {
  query.value       = ''
  suggestions.value = []
  open.value        = false
}

function close() { open.value = false }

function onBlur() {
  focused.value = false
  setTimeout(() => { open.value = false }, 150)
}

function highlight(title) {
  const q = query.value.replace(/[.*+?^${}()|[\]\\]/g, '\\$&')
  return title.replace(new RegExp(`(${q})`, 'gi'), '<mark>$1</mark>')
}
</script>

<style scoped>
.search-wrap { position: relative; }

.search-box {
  display: flex;
  align-items: center;
  gap: 10px;
  background: var(--surface-1);
  border: 1px solid var(--n300);
  border-radius: 6px;
  padding: 0 14px;
  height: 44px;
  transition: border-color 0.15s, box-shadow 0.15s;
}

.search-box.focused {
  border-color: var(--n700);
  box-shadow: 0 0 0 3px rgba(38, 38, 38, 0.06);
}

.search-box.open {
  border-radius: 6px 6px 0 0;
  border-bottom-color: var(--n200);
}

.search-icon {
  width: 15px;
  height: 15px;
  color: var(--n400);
  flex-shrink: 0;
}

input {
  flex: 1;
  border: none;
  outline: none;
  font-family: inherit;
  font-size: 0.88rem;
  letter-spacing: -0.31px;
  background: transparent;
  color: var(--n800);
}

input::placeholder { color: var(--n400); }

.clear-btn {
  background: none;
  border: none;
  cursor: pointer;
  color: var(--n400);
  font-size: 0.72rem;
  padding: 4px;
  line-height: 1;
  font-family: inherit;
  transition: color 0.1s;
}
.clear-btn:hover { color: var(--n700); }

.dropdown {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  background: var(--surface-1);
  border: 1px solid var(--n700);
  border-top: none;
  border-radius: 0 0 6px 6px;
  list-style: none;
  z-index: 100;
  overflow: hidden;
  box-shadow: 0 8px 24px rgba(0, 0, 0, 0.08);
}

.dropdown li {
  padding: 10px 14px;
  font-size: 0.88rem;
  letter-spacing: -0.31px;
  cursor: pointer;
  color: var(--n800);
  transition: background 0.1s;
  border-bottom: 1px solid var(--n200);
}
.dropdown li:last-child { border-bottom: none; }

.dropdown li:hover,
.dropdown li.active { background: var(--surface-2); }

.dropdown li :deep(mark) {
  background: none;
  font-weight: 600;
  color: var(--n900);
}

.no-results {
  position: absolute;
  top: 100%;
  left: 0;
  right: 0;
  background: var(--surface-1);
  border: 1px solid var(--n700);
  border-top: none;
  border-radius: 0 0 6px 6px;
  padding: 12px 14px;
  font-size: 0.82rem;
  letter-spacing: -0.31px;
  color: var(--n500);
}
</style>
