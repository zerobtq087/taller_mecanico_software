<template>
  <div class="module-stack">
    <div class="module-toolbar">
      <div>
        <p class="eyebrow">Técnico</p>
        <h3>Órdenes asignadas y diagnóstico</h3>
      </div>
      <v-btn color="secondary" prepend-icon="mdi-refresh" :loading="loading" @click="loadOrders">Actualizar</v-btn>
    </div>

    <v-alert type="info" variant="tonal" density="compact">
      Solo puedes modificar órdenes que te fueron asignadas y que no estén cerradas.
    </v-alert>

    <v-data-table :headers="headers" :items="orders" :loading="loading" item-value="id" class="data-table">
      <template #item.status="{ item }"><v-chip size="small" color="secondary">{{ item.status }}</v-chip></template>
      <template #item.actions="{ item }">
        <v-tooltip text="Diagnosticar orden" location="top">
          <template #activator="{ props }"><v-btn v-bind="props" icon="mdi-tools" variant="text" color="primary" aria-label="Diagnosticar orden" @click="openOrder(item)" /></template>
        </v-tooltip>
      </template>
    </v-data-table>

    <v-dialog v-model="dialog" max-width="900" aria-label="Diagnóstico de orden">
      <v-card class="dialog-card dialog-card--form">
        <v-card-title>Orden #{{ selected?.id }} · {{ selected?.vehicleLabel }}</v-card-title>
        <v-card-text v-if="selected">
          <p class="mb-4"><strong>Reporte del cliente:</strong> {{ selected.reportedIssue }}</p>
          <v-select v-model="statusForm.status" :items="orderStatuses" label="Estatus de orden" :disabled="selected.status === 'CANCELADA'" />
          <v-alert v-if="selected.status === 'ASIGNADA'" type="info" density="compact" variant="tonal" class="mb-3">Inicia el diagnóstico para registrar fallas y después marcarlo como terminado.</v-alert>
          <div class="dialog-actions mb-6">
            <v-btn v-if="selected.status === 'ASIGNADA'" color="secondary" :loading="saving" @click="startDiagnosis">Iniciar diagnóstico</v-btn>
            <v-btn color="primary" :loading="saving" :disabled="selected.status !== 'EN_DIAGNOSTICO'" @click="saveStatus">Terminar diagnóstico</v-btn>
          </div>
          <h4>Fallas y diagnóstico</h4>
          <v-list v-if="selected.faults?.length" lines="three" class="mb-4">
            <v-list-item v-for="fault in selected.faults" :key="fault.id">
              <v-list-item-title>{{ fault.description }} · {{ fault.status }}</v-list-item-title>
              <v-list-item-subtitle>{{ fault.diagnosis || 'Pendiente de diagnóstico' }}</v-list-item-subtitle>
              <template #append>
                <v-btn icon="mdi-pencil" variant="text" size="small" aria-label="Editar falla" :disabled="selected.status === 'CANCELADA'" @click="openFault(fault)" />
              </template>
            </v-list-item>
          </v-list>
          <v-alert v-else type="info" variant="tonal" class="mb-4">Aún no hay fallas registradas.</v-alert>
          <v-form v-if="selected.status === 'EN_DIAGNOSTICO'" class="data-form" @submit.prevent="addFault">
            <v-textarea v-model="newFault.description" label="Nueva falla detectada" maxlength="500" counter="500" />
            <v-btn color="secondary" type="submit" :loading="saving">Registrar falla</v-btn>
          </v-form>
          <v-form v-if="editingFault" class="data-form mt-6" @submit.prevent="saveFault">
            <h4>Actualizar falla</h4>
            <v-textarea v-model="faultForm.diagnosis" label="Diagnóstico técnico" maxlength="1000" counter="1000" />
            <v-select v-model="faultForm.status" :items="faultStatuses" label="Estatus de falla" />
            <div class="dialog-actions"><v-btn variant="text" @click="editingFault = null">Cancelar</v-btn><v-btn color="primary" type="submit" :loading="saving">Guardar diagnóstico</v-btn></div>
          </v-form>
          <v-form v-if="selected.status === 'EN_DIAGNOSTICO'" class="data-form mt-6" @submit.prevent="saveChecklist">
            <h4>Checklist de inspección</h4>
            <v-alert type="info" density="compact" variant="tonal" class="mb-3">Completa los nueve puntos antes de terminar el diagnóstico. Las fotos son opcionales.</v-alert>
            <div v-for="item in checklist" :key="item.code" class="checklist-row">
              <strong>{{ item.label }}</strong>
              <v-select v-model="item.result" :items="inspectionResults" label="Resultado" density="compact" />
              <v-text-field v-model="item.comment" label="Comentario" density="compact" maxlength="1000" />
              <v-file-input v-model="item.photo" label="Foto opcional" accept="image/*" density="compact" prepend-icon="mdi-camera" />
            </div>
            <v-textarea v-model="checklistFindings" label="Hallazgos generales" maxlength="1600" counter="1600" />
            <v-btn color="secondary" type="submit" :loading="saving">Guardar checklist</v-btn>
          </v-form>
        </v-card-text>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import Swal from 'sweetalert2'
import { onMounted, reactive, ref } from 'vue'
import { workshopFacade } from '../facades/workshopFacade'

const headers = [
  { title: 'Vehículo', key: 'vehicleLabel' }, { title: 'Cliente', key: 'customerName' },
  { title: 'Taller', key: 'workshopName' }, { title: 'Estatus', key: 'status' },
  { title: '', key: 'actions', sortable: false },
]
const orderStatuses = ['EN_DIAGNOSTICO', 'DIAGNOSTICADA']
const faultStatuses = ['REPORTADA', 'DIAGNOSTICADA', 'REPARADA', 'DESCARTADA']
const inspectionResults = ['BIEN', 'REQUIERE_ATENCION', 'URGENTE']
const inspectionDefinitions = [['FRENOS', 'Frenos'], ['BOLSAS_AIRE', 'Bolsas de aire'], ['ACEITE_LIQUIDOS', 'Aceite y líquidos'], ['LUCES', 'Luces'], ['LLANTAS_ROTACION', 'Llantas y rotación'], ['FILTRO_AIRE', 'Filtro de aire'], ['BATERIA', 'Batería'], ['SUSPENSION', 'Suspensión'], ['OTROS', 'Otros']]
const orders = ref([]); const loading = ref(false); const saving = ref(false); const dialog = ref(false); const selected = ref(null); const editingFault = ref(null)
const statusForm = reactive({ status: '' }); const newFault = reactive({ description: '' }); const faultForm = reactive({ diagnosis: '', status: '' })
const checklist = ref([]); const checklistFindings = ref('')
onMounted(loadOrders)
async function loadOrders() { loading.value = true; try { orders.value = await workshopFacade.orders.technicianList() } finally { loading.value = false } }
function openOrder(order) { selected.value = order; statusForm.status = order.status; newFault.description = ''; editingFault.value = null; loadChecklist(order); dialog.value = true }
async function refreshSelected() { await loadOrders(); selected.value = orders.value.find((order) => order.id === selected.value?.id) || null; if (selected.value) loadChecklist(selected.value) }
async function saveStatus() { try { saving.value = true; await workshopFacade.orders.updateStatus(selected.value.id, { status: 'DIAGNOSTICADA' }); await refreshSelected(); await Swal.fire('Diagnóstico terminado', 'La orden ya puede cotizarse.', 'success') } catch (error) { await Swal.fire('No se pudo actualizar', error.message, 'error') } finally { saving.value = false } }
async function startDiagnosis() { try { saving.value = true; await workshopFacade.orders.updateStatus(selected.value.id, { status: 'EN_DIAGNOSTICO' }); await refreshSelected(); await Swal.fire('Diagnóstico iniciado', 'Ya puedes registrar fallas y diagnóstico.', 'success') } catch (error) { await Swal.fire('No se pudo iniciar', error.message, 'error') } finally { saving.value = false } }
async function addFault() { try { if (!newFault.description.trim()) throw new Error('Describe la falla detectada.'); saving.value = true; await workshopFacade.orders.addFault(selected.value.id, { description: newFault.description.trim() }); await refreshSelected(); newFault.description = '' } catch (error) { await Swal.fire('No se pudo registrar', error.message, 'error') } finally { saving.value = false } }
function openFault(fault) { editingFault.value = fault; faultForm.diagnosis = fault.diagnosis || ''; faultForm.status = fault.status }
async function saveFault() { try { saving.value = true; await workshopFacade.orders.updateFault(selected.value.id, editingFault.value.id, { diagnosis: faultForm.diagnosis, status: faultForm.status }); await refreshSelected(); editingFault.value = null } catch (error) { await Swal.fire('No se pudo actualizar', error.message, 'error') } finally { saving.value = false } }
function loadChecklist(order) {
  const existing = new Map((order.inspections || []).map((item) => [item.code, item]))
  checklist.value = inspectionDefinitions.map(([code, label]) => ({ code, label, result: existing.get(code)?.result || 'BIEN', comment: existing.get(code)?.comment || '', photo: null }))
  checklistFindings.value = order.diagnosisSummary || ''
}
async function saveChecklist() {
  try {
    saving.value = true
    await workshopFacade.orders.saveChecklist(selected.value.id, { items: checklist.value.map(({ code, result, comment }) => ({ code, result, comment })), generalFindings: checklistFindings.value })
    for (const item of checklist.value) {
      const photo = Array.isArray(item.photo) ? item.photo[0] : item.photo
      if (photo) await workshopFacade.orders.uploadChecklistPhoto(selected.value.id, item.code, photo)
    }
    await refreshSelected()
    await Swal.fire('Checklist guardado', 'La revisión quedó vinculada al folio.', 'success')
  } catch (error) { await Swal.fire('No se pudo guardar', error.message, 'error') } finally { saving.value = false }
}
</script>
