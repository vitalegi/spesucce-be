<script setup lang="ts">
import type { ChartData, ChartOptions } from 'chart.js'
import { Chart } from 'vue-chartjs'
import './chartSetup'

/**
 * Grafico a barre (vue-chartjs): aggiorna il grafico esistente quando cambiano dati o opzioni. Accetta anche
 * serie `type: 'line'` sopra le barre (il netto di Entrate e uscite).
 */
defineProps<{ data: ChartData<'bar' | 'line'>; options: ChartOptions<'bar'> }>()
</script>

<template>
  <Chart type="bar" :data="data" :options="options" />
</template>
