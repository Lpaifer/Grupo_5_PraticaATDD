<script setup>
import AfWorkspace from './components/af/AfWorkspace.vue'
import LegacyApp from './LegacyApp.vue'

const af = import.meta.env.VITE_AF === 'true'
</script>

<template>
  <AfWorkspace v-if="af" />
  <LegacyApp v-else />
</template>
