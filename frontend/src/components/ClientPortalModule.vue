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
          <div v-if="order.inspections?.length" class="mt-4">
            <strong>Checklist de diagnóstico</strong>
            <v-list density="compact" lines="two">
              <v-list-item v-for="item in order.inspections" :key="item.id" :title="inspectionLabel(item.code)" :subtitle="item.comment || 'Sin comentarios'">
                <template #append><v-chip size="small" :color="inspectionColor(item.result)">{{ item.result.replace('_', ' ') }}</v-chip></template>
              </v-list-item>
            </v-list>
            <p v-if="order.diagnosisSummary"><strong>Hallazgos generales:</strong> {{ order.diagnosisSummary }}</p>
          </div>
          <v-alert v-if="order.status === 'COTIZADA'" type="warning" density="compact" variant="tonal" class="mt-3">Tienes una cotización pendiente de respuesta.</v-alert>
          <div v-if="order.status === 'COTIZADA'" class="dialog-actions mt-3"><v-btn color="success" :loading="savingId === order.id" @click="approve(order)">Aprobar cotización</v-btn><v-btn color="error" variant="tonal" :loading="savingId === order.id" @click="reject(order)">Rechazar cotización</v-btn></div>
          <v-chip v-if="order.quotes?.[0]" class="mt-3" color="secondary">{{ order.quotes[0].folio }} · {{ order.quotes[0].status }} · {{ money(order.quotes[0].total) }}</v-chip>
        </v-expansion-panel-text>
      </v-expansion-panel>
    </v-expansion-panels>
    <v-alert v-else-if="!loading" type="info" variant="tonal" class="mt-4">No tienes órdenes de servicio registradas.</v-alert>
  </div>
</template>

<script setup>
import Swal from 'sweetalert2'
import { onMounted, ref } from 'vue'
import { workshopFacade } from '../facades/workshopFacade'
const orders = ref([]); const loading = ref(false); const savingId = ref(null)
onMounted(loadOrders)
async function loadOrders() { loading.value = true; try { orders.value = await workshopFacade.orders.clientList() } finally { loading.value = false } }
async function approve(order) { try { savingId.value = order.id; await workshopFacade.orders.clientApproveQuote(order.id); await loadOrders(); await Swal.fire('Cotización aprobada', 'Tu taller puede continuar con la reparación.', 'success') } catch (error) { await Swal.fire('No se pudo aprobar', error.message, 'error') } finally { savingId.value = null } }
async function reject(order) { const { value: reason } = await Swal.fire({ title: 'Rechazar cotización', input: 'textarea', inputLabel: 'Motivo obligatorio', showCancelButton: true, confirmButtonText: 'Rechazar' }); if (!reason) return; try { savingId.value = order.id; await workshopFacade.orders.clientRejectQuote(order.id, reason); await loadOrders(); await Swal.fire('Cotización rechazada', 'El taller podrá preparar una nueva versión.', 'success') } catch (error) { await Swal.fire('No se pudo rechazar', error.message, 'error') } finally { savingId.value = null } }
function money(value) { return new Intl.NumberFormat('es-MX', { style: 'currency', currency: 'MXN' }).format(value || 0) }
function inspectionLabel(code) { return ({ FRENOS: 'Frenos', BOLSAS_AIRE: 'Bolsas de aire', ACEITE_LIQUIDOS: 'Aceite y líquidos', LUCES: 'Luces', LLANTAS_ROTACION: 'Llantas y rotación', FILTRO_AIRE: 'Filtro de aire', BATERIA: 'Batería', SUSPENSION: 'Suspensión', OTROS: 'Otros' })[code] || code }
function inspectionColor(result) { return result === 'BIEN' ? 'success' : result === 'URGENTE' ? 'error' : 'warning' }
</script>
