<template>
  <a-card class="chart-card" :title="chart.title">
    <div v-if="chart.type === 'image' && chart.base64" class="chart-image">
      <img :src="'data:image/png;base64,' + chart.base64" :alt="chart.title" />
    </div>
    <div v-else-if="chart.echartsOption" ref="chartRef" class="chart-echarts"></div>
    <p v-if="chart.description" class="chart-desc">{{ chart.description }}</p>
  </a-card>
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch, nextTick } from 'vue'
import * as echarts from 'echarts'

const props = defineProps<{
  chart: {
    id: string
    title: string
    type: string
    echartsOption?: any
    base64?: string
    description?: string
  }
}>()

const chartRef = ref<HTMLElement>()
let chartInstance: echarts.ECharts | null = null
let observer: ResizeObserver | null = null

function initChart() {
  if (!chartRef.value || !props.chart.echartsOption) return
  if (chartRef.value.clientWidth === 0) return
  if (chartInstance) chartInstance.dispose()
  chartInstance = echarts.init(chartRef.value)
  chartInstance.setOption(props.chart.echartsOption)
}

onMounted(() => {
  if (props.chart.echartsOption) {
    nextTick(() => initChart())
    // Retry when container becomes visible (handles v-show)
    observer = new ResizeObserver(() => {
      if (!chartInstance && chartRef.value?.clientWidth) {
        initChart()
      } else {
        chartInstance?.resize()
      }
    })
    if (chartRef.value) observer.observe(chartRef.value)
    window.addEventListener('resize', () => chartInstance?.resize())
  }
})

watch(() => props.chart.echartsOption, () => {
  if (props.chart.echartsOption) {
    nextTick(() => initChart())
  }
})

onUnmounted(() => {
  observer?.disconnect()
  chartInstance?.dispose()
})
</script>

<style scoped>
.chart-card { margin-bottom: 16px; }
.chart-echarts { width: 100%; height: 400px; }
.chart-image img { max-width: 100%; border-radius: 8px; }
.chart-desc { margin-top: 12px; color: #666; font-size: 14px; }
</style>
