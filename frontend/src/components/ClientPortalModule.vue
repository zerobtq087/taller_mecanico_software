<template>
  <div class="module-stack">
    <div class="module-toolbar"><div><p class="eyebrow">Mi vehículo</p><h3>Servicios, fallas y avance</h3></div><v-btn color="secondary" prepend-icon="mdi-refresh" :loading="loading" @click="loadOrders">Actualizar</v-btn></div>
    <v-alert type="info" variant="tonal" density="compact">Consulta el avance de tus vehículos. Los diagnósticos son registrados por el técnico asignado.</v-alert>
    <v-expansion-panels v-if="orders.length" variant="accordion" class="mt-4">
      <v-expansion-panel v-for="order in orders" :key="order.id">
        <v-expansion-panel-title>{{ order.vehicleLabel }} · {{ order.status }}</v-expansion-panel-title>
        <v-expansion-panel-text>
          <p><strong>Taller:</strong> {{ order.workshopName }}</p><p><strong>Reporte:</strong> {{ order.reportedIssue }}</p>
          <v-list lines="two"><v-list-item v-for="fault in order.faults" :key="fault.id" :title="`${fault.description} · ${fault.status}`" :subtitle="fault.diagnosis || 'Pendiente de diagnóstico'" /></v-list>
          <v-alert v-if="!order.faults?.length" type="info" density="compact" variant="tonal">El técnico aún no registra fallas para esta orden.</v-alert>
        </v-expansion-panel-text>
      </v-expansion-panel>
    </v-expansion-panels>
    <v-alert v-else-if="!loading" type="info" variant="tonal" class="mt-4">No tienes órdenes de servicio registradas.</v-alert>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { workshopFacade } from '../facades/workshopFacade'
const orders = ref([]); const loading = ref(false)
onMounted(loadOrders)
async function loadOrders() { loading.value = true; try { orders.value = await workshopFacade.orders.clientList() } finally { loading.value = false } }
</script>
