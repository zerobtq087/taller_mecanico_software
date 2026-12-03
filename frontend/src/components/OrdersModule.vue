<template>
  <div class="module-stack">
    <div class="module-toolbar">
      <div><p class="eyebrow">Operación</p><h3>Órdenes de reparación</h3></div>
      <v-btn color="primary" prepend-icon="mdi-clipboard-plus" @click="openCreate">Nueva orden</v-btn>
    </div>
    <div class="module-toolbar">
      <v-text-field v-model="search" label="Buscar por folio, cliente o placas" clearable density="compact" @keyup.enter="load" />
      <v-select v-model="status" :items="statuses" label="Estado" clearable density="compact" @update:model-value="load" />
    </div>
    <v-data-table-server :headers="headers" :items="orders" :items-length="total" :loading="loading" item-value="id" class="data-table" @update:options="load">
      <template #item.status="{ item }"><v-chip size="small" color="secondary">{{ item.status }}</v-chip></template>
      <template #item.actions="{ item }"><v-btn icon="mdi-eye" variant="text" aria-label="Ver detalle" title="Ver detalle" @click="openDetail(item.id)" /></template>
    </v-data-table-server>

    <v-dialog v-model="formDialog" max-width="1000">
      <v-card class="dialog-card dialog-card--form">
        <v-card-title>{{ editingOrderId ? `Corregir orden ${selected?.folio || ''}` : 'Nueva orden de recepción' }}</v-card-title>
        <v-card-text>
          <v-form class="data-form" @submit.prevent="saveOrder">
            <v-alert v-if="!editingOrderId" type="info" variant="tonal" density="compact">La fecha y hora de entrada se registran automáticamente. Técnico y al menos una fotografía son obligatorios; puedes seleccionar varias fotos.</v-alert>
            <v-autocomplete v-if="!editingOrderId" v-model="form.customerId" :items="customers" item-title="fullName" item-value="id" label="Cliente *" @update:model-value="loadVehicles" />
            <v-select v-if="!editingOrderId" v-model="form.vehicleId" :items="vehicles" item-title="label" item-value="id" label="Vehículo *" @update:model-value="loadVehicleData" />
            <div class="form-grid">
              <v-select v-if="!editingOrderId" v-model="form.workshopId" :items="workshops" item-title="name" item-value="id" label="Taller *" />
              <v-select v-if="!editingOrderId" v-model="form.mechanicUserId" :items="mechanics" item-title="name" item-value="id" label="Técnico asignado *" />
              <v-text-field v-model.number="form.receivedMileage" type="number" min="0" label="Kilometraje *" />
              <v-select v-model="form.fuelLevel" :items="fuelLevels" label="Nivel de gasolina *" />
            </div>
            <div class="form-grid">
              <v-text-field :model-value="selectedVehicle?.color || selected?.vehicleColor || ''" label="Color del vehículo" readonly />
              <v-text-field :model-value="selectedCustomer?.email || selected?.customerEmail || ''" label="Correo del cliente" readonly />
              <v-text-field v-model="form.estimatedDeliveryAt" type="datetime-local" label="Entrega estimada *" />
            </div>
            <p class="form-label">Accesorios recibidos</p>
            <div class="form-grid"><v-select v-model="form.hasJack" :items="yesNo" label="¿Trae gato? *" /><v-select v-model="form.hasSpareTire" :items="yesNo" label="¿Trae llanta de refacción? *" /></div>
            <p class="form-label">Desperfectos de ingreso</p>
            <div class="check-row"><v-checkbox v-model="form.damageDents" label="Golpes" /><v-checkbox v-model="form.damageScratches" label="Rayones" /><v-checkbox v-model="form.damageBrokenGlass" label="Cristal roto" /><v-checkbox v-model="form.damageDamagedHeadlight" label="Faro dañado" /><v-checkbox v-model="form.damageOther" label="Otros" /></div>
            <v-textarea v-model="form.damageDetails" label="Detalle de desperfectos" maxlength="1200" />
            <v-textarea v-model="form.reportedIssue" label="Lo que reporta el cliente *" maxlength="600" />
            <v-textarea v-model="form.workDescription" label="Descripción de lo que se le va a hacer *" maxlength="1200" />
            <v-textarea v-model="form.belongings" label="Objetos dejados dentro" />
            <v-textarea v-model="form.generalNotes" label="Observaciones generales" />
            <v-file-input v-if="!editingOrderId" v-model="initialPhotos" label="Fotografías de ingreso *" accept="image/*" multiple show-size :rules="[photoRule]" />

            <section class="checklist-panel">
              <div class="checklist-heading"><div><p class="form-label">Trabajos adicionales</p><small>Marca los trabajos que formarán parte de la orden.</small></div><v-btn size="small" variant="tonal" prepend-icon="mdi-plus" @click="addWork">Agregar trabajo</v-btn></div>
              <p v-if="!workRows.length" class="empty-checklist">Sin trabajos adicionales registrados.</p>
              <div v-for="(work, index) in workRows" :key="work.key" class="checklist-row">
                <v-checkbox v-model="work.selected" :aria-label="`Incluir trabajo ${index + 1}`" label="Incluir" hide-details density="compact" />
                <v-text-field v-model="work.description" :disabled="!work.selected" :label="`Trabajo ${index + 1}`" hide-details density="compact" />
                <v-btn icon="mdi-close" size="small" variant="text" :aria-label="`Quitar trabajo ${index + 1}`" title="Quitar trabajo" @click="removeWork(index)" />
              </div>
            </section>

            <section class="checklist-panel">
              <div class="checklist-heading"><div><p class="form-label">Piezas</p><small>Registra la pieza y marca si debe entregarse la pieza retirada al cliente.</small></div><v-btn size="small" variant="tonal" prepend-icon="mdi-plus" @click="addPart">Agregar pieza</v-btn></div>
              <p v-if="!partRows.length" class="empty-checklist">Sin piezas registradas.</p>
              <div v-for="(part, index) in partRows" :key="part.key" class="part-row">
                <v-text-field v-model="part.description" :label="`Pieza ${index + 1}`" hide-details density="compact" />
                <v-text-field v-model.number="part.quantity" type="number" min="1" label="Cantidad" hide-details density="compact" />
                <v-select v-model="part.suppliedBy" :items="partSuppliers" label="La proporciona" hide-details density="compact" />
                <v-checkbox v-model="part.returnOldPart" label="Entregar pieza retirada al cliente" hide-details density="compact" />
                <v-btn icon="mdi-close" size="small" variant="text" :aria-label="`Quitar pieza ${index + 1}`" title="Quitar pieza" @click="removePart(index)" />
              </div>
            </section>
            <div class="dialog-actions"><v-btn variant="text" @click="formDialog=false">Cancelar</v-btn><v-btn color="primary" type="submit" :loading="saving">{{ editingOrderId ? 'Guardar corrección' : 'Crear orden' }}</v-btn></div>
          </v-form>
        </v-card-text>
      </v-card>
    </v-dialog>

    <v-dialog v-model="detailDialog" max-width="1080">
      <v-card class="dialog-card dialog-card--form">
        <v-card-title>Orden {{ selected?.folio }} · {{ selected?.status }}</v-card-title>
        <v-card-text v-if="selected">
          <p><strong>Cliente:</strong> {{ selected.customerName }} · {{ selected.customerPhone }} · {{ selected.customerEmail }}</p>
          <p><strong>Vehículo:</strong> {{ selected.vehicleLabel }} · {{ selected.vehicleColor }} · VIN {{ selected.vehicleVin }}</p>
          <p><strong>Técnico:</strong> {{ selected.mechanicName }} · <strong>Entrada:</strong> {{ formatDate(selected.openedAt) }} · <strong>Entrega estimada:</strong> {{ formatDate(selected.estimatedDeliveryAt) }} · <strong>Entrega real:</strong> {{ formatDate(selected.deliveredAt) }}</p>
          <p><strong>Trabajo a realizar:</strong> {{ selected.workDescription }}</p>
          <v-file-input v-model="detailPhotos" label="Agregar fotografías de recepción" accept="image/*" multiple show-size :rules="[photoRule]" @update:model-value="uploadPhotos" />
          <div class="chip-row"><v-btn v-for="photo in selected.photos" :key="photo.id" size="small" color="secondary" variant="tonal" prepend-icon="mdi-image" @click="previewPhoto(photo)">Ver foto {{ photo.id }}</v-btn></div>
          <p v-if="!selected.photos.length" class="empty-checklist">No hay fotografías de recepción.</p>
          <v-list density="compact"><v-list-subheader>Historial</v-list-subheader><v-list-item v-for="entry in history" :key="entry.id" :title="entry.action" :subtitle="`${entry.detail} · ${entry.performedByName}`" /></v-list>
          <div class="dialog-actions"><v-btn v-if="['RECIBIDA','ASIGNADA'].includes(selected.status)" variant="tonal" @click="openEdit">Corregir datos</v-btn><v-btn v-if="selected.status === 'ASIGNADA'" color="primary" @click="startDiagnosis">Enviar a diagnóstico</v-btn><v-btn v-if="selected.status === 'APROBADA' && !selected.deliveredAt" color="success" @click="deliver">Entregar vehículo</v-btn><v-btn variant="tonal" @click="downloadReceipt">PDF orden y cotización</v-btn><v-btn v-if="canCancel && selected.status !== 'CANCELADA'" color="error" variant="tonal" @click="cancelOrder">Cancelar orden</v-btn></div>
          <v-divider class="my-4" />
          <section class="quote-section">
            <h4>Cotización</h4>
            <p v-if="selected.quotes?.length" class="quote-summary">Folio: <strong>{{ selected.quotes[0].folio }}</strong> · Estado: <strong>{{ selected.quotes[0].status }}</strong> · Total {{ money(selected.quotes[0].total) }}</p>
            <p v-else class="quote-summary">Folio {{ selected.folio }} · Cotización pendiente.</p>
            <v-alert v-if="selected.status === 'ASIGNADA'" type="warning" density="compact" variant="tonal">Envía la orden a diagnóstico. Después el técnico debe registrar y terminar el diagnóstico para habilitar la cotización.</v-alert>
            <v-alert v-else-if="['RECIBIDA', 'EN_DIAGNOSTICO'].includes(selected.status)" type="warning" density="compact" variant="tonal">Falta el diagnóstico del técnico. El técnico debe terminar el diagnóstico antes de generar la cotización.</v-alert>
            <v-alert v-else-if="selected.status === 'COTIZADA'" type="info" density="compact" variant="tonal">La cotización está pendiente de la respuesta del cliente.</v-alert>
            <v-alert v-else-if="selected.status === 'APROBADA'" type="success" density="compact" variant="tonal">La cotización fue aprobada y la orden está lista para reparación.</v-alert>
            <v-table class="quote-table"><thead><tr><th>Tipo</th><th>Descripción</th><th>Proporciona</th><th>Cantidad</th><th>Precio / referencia</th><th>Mano de obra (15 %)</th><th>Importe</th><th aria-label="Acciones" /></tr></thead><tbody><tr v-for="(line, index) in quoteRows" :key="line.key"><td><v-select v-model="line.lineType" :items="quoteTypes" hide-details density="compact" @update:model-value="onQuoteTypeChanged(line)" /></td><td><v-text-field v-model="line.description" hide-details density="compact" :aria-label="`Descripción ${index + 1}`" /></td><td><v-select v-if="line.lineType === 'PIEZA'" v-model="line.providedBy" :items="partSuppliers" hide-details density="compact" @update:model-value="onQuoteProviderChanged(line)" /><span v-else>—</span></td><td><v-text-field v-model.number="line.quantity" type="number" min="0.01" step="0.01" hide-details density="compact" /></td><td><v-text-field v-model.number="line.unitPrice" type="number" min="0" step="0.01" hide-details density="compact" prefix="$" :label="isCustomerPart(line) ? 'Valor de referencia' : undefined" /></td><td><strong v-if="line.lineType === 'PIEZA'">{{ money(laborAmount(line)) }}</strong><span v-else>—</span></td><td class="quote-amount">{{ money(lineTotal(line)) }}</td><td><v-btn icon="mdi-close" size="small" variant="text" :aria-label="`Quitar renglón ${index + 1}`" title="Quitar renglón" @click="removeQuoteLine(index)" /></td></tr></tbody></v-table>
            <v-btn size="small" variant="tonal" prepend-icon="mdi-plus" @click="addQuoteLine">Agregar renglón</v-btn>
            <div class="quote-totals"><span>Subtotal: <strong>{{ money(quoteSubtotal) }}</strong></span><span>IVA 16%: <strong>{{ money(quoteTax) }}</strong></span><span>Total: <strong>{{ money(quoteTotal) }}</strong></span></div>
            <v-text-field v-model="quoteValidUntil" type="datetime-local" label="Vigencia" />
            <div class="dialog-actions"><v-btn color="primary" :disabled="!canGenerateQuote" @click="quote">Generar cotización</v-btn><v-btn v-if="selected.status === 'COTIZADA'" color="success" @click="approveQuote">Aprobar cotización</v-btn><v-btn v-if="selected.status === 'COTIZADA'" color="error" variant="tonal" @click="rejectQuote">Rechazar cotización</v-btn><v-btn v-for="q in selected.quotes" :key="q.id" variant="tonal" @click="downloadQuote(q.id)">PDF {{ q.folio }}</v-btn></div>
          </section>
        </v-card-text>
      </v-card>
    </v-dialog>

    <v-dialog v-model="photoDialog" max-width="900"><v-card class="dialog-card"><v-card-title>Fotografía de recepción</v-card-title><v-card-text class="photo-preview"><v-img v-if="previewPhotoUrl" :src="previewPhotoUrl" max-height="620" contain alt="Evidencia fotográfica de la orden" /></v-card-text><v-card-actions><v-spacer /><v-btn @click="photoDialog=false">Cerrar</v-btn></v-card-actions></v-card></v-dialog>
  </div>
</template>

<script setup>
import Swal from 'sweetalert2'
import { computed, onMounted, reactive, ref } from 'vue'
import { workshopFacade } from '../facades/workshopFacade'

defineProps({ canCancel: { type: Boolean, default: false } })

const headers = [{ title: 'Folio', key: 'folio' }, { title: 'Cliente', key: 'customerName' }, { title: 'Vehículo', key: 'vehicleLabel' }, { title: 'Estado', key: 'status' }, { title: 'Técnico', key: 'mechanicName' }, { title: '', key: 'actions', sortable: false }]
const statuses = ['RECIBIDA', 'ASIGNADA', 'EN_DIAGNOSTICO', 'DIAGNOSTICADA', 'COTIZADA', 'APROBADA', 'RECHAZADA', 'CANCELADA']
const fuelLevels = ['RESERVA', 'CUARTO', 'MITAD', 'TRES_CUARTOS', 'LLENO']
const yesNo = [{ title: 'Sí', value: true }, { title: 'No', value: false }]
const partSuppliers = [{ title: 'Taller', value: 'TALLER' }, { title: 'Cliente', value: 'CLIENTE' }]
const quoteTypes = [{ title: 'Pieza', value: 'PIEZA' }, { title: 'Mano de obra', value: 'MANO_OBRA' }, { title: 'Trabajo extra', value: 'TRABAJO_EXTRA' }]
const orders = ref([]); const total = ref(0); const loading = ref(false); const saving = ref(false); const search = ref(''); const status = ref(null)
const formDialog = ref(false); const detailDialog = ref(false); const photoDialog = ref(false); const previewPhotoUrl = ref(''); const selected = ref(null); const history = ref([])
const customers = ref([]); const vehicles = ref([]); const workshops = ref([]); const mechanics = ref([]); const selectedCustomer = ref(null); const selectedVehicle = ref(null)
const initialPhotos = ref([]); const detailPhotos = ref([]); const workRows = ref([]); const partRows = ref([]); const quoteRows = ref([]); const quoteValidUntil = ref(''); const editingOrderId = ref(null); const form = reactive(empty())
const quoteSubtotal = computed(() => quoteRows.value.reduce((totalValue, line) => totalValue + lineTotal(line), 0))
const quoteTax = computed(() => quoteSubtotal.value * .16)
const quoteTotal = computed(() => quoteSubtotal.value + quoteTax.value)
const canGenerateQuote = computed(() => selected.value?.status === 'DIAGNOSTICADA' || selected.value?.status === 'RECHAZADA')

onMounted(async () => { await Promise.all([load(), loadOptions()]) })
async function load(options = { page: 1, itemsPerPage: 10 }) { loading.value = true; try { const result = await workshopFacade.orders.list({ page: (options.page || 1) - 1, size: options.itemsPerPage || 10, search: search.value, status: status.value }); orders.value = result.content || []; total.value = result.totalElements || 0 } finally { loading.value = false } }
async function loadOptions() { const [customerPage, workshopList, userPage] = await Promise.all([workshopFacade.customers.list({ page: 0, size: 100 }), workshopFacade.workshops.list(), workshopFacade.users.list(false, { page: 0, size: 100 })]); customers.value = customerPage.content || []; workshops.value = workshopList.content || workshopList; mechanics.value = (userPage.content || []).filter((user) => user.enabled && user.roles?.includes('MECANICO')) }
function openCreate() { editingOrderId.value = null; Object.assign(form, empty()); vehicles.value = []; selectedCustomer.value = null; selectedVehicle.value = null; initialPhotos.value = []; workRows.value = []; partRows.value = []; formDialog.value = true }
async function loadVehicles() { selectedCustomer.value = customers.value.find((item) => item.id === form.customerId) || null; vehicles.value = (await workshopFacade.customers.vehicles(form.customerId)).map((vehicle) => ({ ...vehicle, label: `${vehicle.make} ${vehicle.model} · ${vehicle.plate}` })); selectedVehicle.value = null }
function loadVehicleData() { selectedVehicle.value = vehicles.value.find((item) => item.id === form.vehicleId) || null; if (selectedVehicle.value?.mileage != null) form.receivedMileage = selectedVehicle.value.mileage }
function openEdit() { editingOrderId.value = selected.value.id; Object.assign(form, { ...empty(), ...selected.value }); workRows.value = (selected.value.works || []).map((item, index) => workRow(item.description, true, index)); partRows.value = (selected.value.parts || []).map((item, index) => partRow(item, index)); formDialog.value = true }
function addWork() { workRows.value.push(workRow()) }
function removeWork(index) { workRows.value.splice(index, 1) }
function addPart() { partRows.value.push(partRow()) }
function removePart(index) { partRows.value.splice(index, 1) }
function workRow(description = '', selected = true, index = Date.now()) { return { key: `work-${index}-${Math.random()}`, selected, description } }
function partRow(value = {}, index = Date.now()) { return { key: `part-${index}-${Math.random()}`, description: value.description || '', quantity: value.quantity || 1, suppliedBy: value.suppliedBy || 'TALLER', returnOldPart: Boolean(value.returnOldPart) } }
async function saveOrder() { try { if (!editingOrderId.value && (!initialPhotos.value?.length || !form.mechanicUserId)) throw new Error('Selecciona técnico y al menos una fotografía de recepción.'); saving.value = true; const payload = { ...form, estimatedDeliveryAt: toIsoInstant(form.estimatedDeliveryAt), works: selectedWorks(), parts: selectedParts() }; const order = editingOrderId.value ? await workshopFacade.orders.update(editingOrderId.value, payload) : await workshopFacade.orders.create(payload, initialPhotos.value); formDialog.value = false; await load(); await openDetail(order.id) } catch (error) { Swal.fire(editingOrderId.value ? 'No se pudo corregir' : 'No se pudo crear', error.message, 'error') } finally { saving.value = false } }
function selectedWorks() { return workRows.value.filter((work) => work.selected && work.description.trim()).map((work) => ({ description: work.description.trim() })) }
function selectedParts() { return partRows.value.filter((part) => part.description.trim()).map((part) => ({ description: part.description.trim(), quantity: Math.max(1, Number(part.quantity) || 1), suppliedBy: part.suppliedBy, returnOldPart: part.returnOldPart })) }
async function openDetail(id) { selected.value = await workshopFacade.orders.get(id); history.value = await workshopFacade.orders.history(id); detailPhotos.value = []; prepareQuoteRows(selected.value); detailDialog.value = true }
async function uploadPhotos(files) { const pending = Array.isArray(files) ? files : files ? [files] : []; if (!pending.length) return; try { for (const photo of pending) { if (photo.size > 10 * 1024 * 1024) throw new Error('Cada fotografía debe pesar máximo 10 MB'); await workshopFacade.orders.uploadPhoto(selected.value.id, photo) } await openDetail(selected.value.id); await Swal.fire('Fotografías agregadas', `${pending.length} evidencia(s) se registraron en la orden.`, 'success') } catch (error) { Swal.fire('No se pudo subir', error.message, 'error') } finally { detailPhotos.value = [] } }
function previewPhoto(photo) { previewPhotoUrl.value = workshopFacade.orders.photoUrl(selected.value.id, photo.id); photoDialog.value = true }
async function deliver() { try { await workshopFacade.orders.deliver(selected.value.id); await load(); await openDetail(selected.value.id); await Swal.fire('Vehículo entregado', 'Se registró la fecha y hora de entrega.', 'success') } catch (error) { Swal.fire('No se pudo entregar', error.message, 'error') } }
async function startDiagnosis() { try { await workshopFacade.orders.startDiagnosis(selected.value.id); await load(); await openDetail(selected.value.id); await Swal.fire('Orden enviada a diagnóstico', 'El técnico asignado ya puede registrar y terminar el diagnóstico.', 'success') } catch (error) { Swal.fire('No se pudo enviar a diagnóstico', error.message, 'error') } }
function prepareQuoteRows(order) {
  const needsAttention = (order.inspections || []).filter((item) => item.result === 'REQUIERE_ATENCION' || item.result === 'URGENTE')
  quoteRows.value = [
    ...(order.parts || []).map((part, index) => quoteRow({ lineType: 'PIEZA', description: part.description, quantity: part.quantity, providedBy: part.suppliedBy, unitPrice: 0, laborUnitPrice: 0 }, `part-${index}`)),
    ...(order.works || []).map((work, index) => quoteRow({ lineType: 'TRABAJO_EXTRA', description: work.description, quantity: 1, providedBy: null, unitPrice: 0 }, `work-${index}`)),
    ...needsAttention.map((item, index) => quoteRow({ lineType: 'TRABAJO_EXTRA', description: `${inspectionLabel(item.code)}${item.comment ? `: ${item.comment}` : ''}`, quantity: 1, providedBy: null, unitPrice: 0 }, `inspection-${index}`)),
  ]
}
function inspectionLabel(code) { return { FRENOS: 'Frenos', BOLSAS_AIRE: 'Bolsas de aire', ACEITE_LIQUIDOS: 'Aceite y líquidos', LUCES: 'Luces', LLANTAS_ROTACION: 'Llantas y rotación', FILTRO_AIRE: 'Filtro de aire', BATERIA: 'Batería', SUSPENSION: 'Suspensión', OTROS: 'Otros' }[code] || code }
function quoteRow(value = {}, key = Date.now()) { return { key: `quote-${key}-${Math.random()}`, lineType: value.lineType || 'MANO_OBRA', description: value.description || '', providedBy: value.providedBy || null, quantity: Number(value.quantity) || 1, unitPrice: Number(value.unitPrice) || 0, laborUnitPrice: value.laborUnitPrice == null ? null : Number(value.laborUnitPrice) } }
function addQuoteLine() { quoteRows.value.push(quoteRow()) }
function removeQuoteLine(index) { quoteRows.value.splice(index, 1) }
function isCustomerPart(line) { return line.lineType === 'PIEZA' && line.providedBy === 'CLIENTE' }
function laborAmount(line) { return line.lineType === 'PIEZA' ? Number((Number(line.unitPrice || 0) * .15).toFixed(2)) : 0 }
function lineTotal(line) { const quantity = Number(line.quantity); const partPrice = isCustomerPart(line) ? 0 : Number(line.unitPrice); const labor = laborAmount(line); return Number.isFinite(quantity) && quantity > 0 && Number.isFinite(partPrice) && Number.isFinite(labor) ? quantity * (partPrice + labor) : 0 }
function onQuoteTypeChanged(line) { if (line.lineType !== 'PIEZA') line.providedBy = null; else if (!line.providedBy) line.providedBy = 'TALLER' }
function onQuoteProviderChanged() { }
function quoteLines() { if (!quoteRows.value.length) throw new Error('Agrega al menos un renglón a la cotización.'); return quoteRows.value.map((line, index) => { const description = line.description.trim(); const quantity = Number(line.quantity); const unitPrice = Number(line.unitPrice); const laborUnitPrice = line.lineType === 'PIEZA' ? laborAmount(line) : null; if (!description) throw new Error(`Indica la descripción del renglón ${index + 1}.`); if (!Number.isFinite(quantity) || quantity <= 0) throw new Error(`La cantidad del renglón ${index + 1} debe ser mayor a cero.`); if (line.lineType === 'PIEZA' && !line.providedBy) throw new Error(`Indica quién proporciona la pieza del renglón ${index + 1}.`); if (!Number.isFinite(unitPrice) || unitPrice <= 0) throw new Error(`El precio o valor de referencia del renglón ${index + 1} debe ser mayor a cero.`); return { lineType: line.lineType, description, providedBy: line.lineType === 'PIEZA' ? line.providedBy : null, quantity, unitPrice, laborUnitPrice } }) }
async function quote() { try { const validUntil = new Date(quoteValidUntil.value); if (Number.isNaN(validUntil.getTime()) || validUntil <= new Date()) throw new Error('Indica una vigencia futura.'); await workshopFacade.orders.createQuote(selected.value.id, { validUntil: validUntil.toISOString(), lines: quoteLines() }); await openDetail(selected.value.id) } catch (error) { Swal.fire('No se pudo cotizar', error.message, 'error') } }
async function approveQuote() { try { await workshopFacade.orders.approveQuote(selected.value.id); await load(); await openDetail(selected.value.id); await Swal.fire('Cotización aprobada', 'La orden está lista para reparación.', 'success') } catch (error) { Swal.fire('No se pudo aprobar', error.message, 'error') } }
async function rejectQuote() { const { value: reason } = await Swal.fire({ title: 'Rechazar cotización', input: 'textarea', inputLabel: 'Motivo obligatorio', showCancelButton: true, confirmButtonText: 'Rechazar' }); if (!reason) return; try { await workshopFacade.orders.rejectQuote(selected.value.id, reason); await load(); await openDetail(selected.value.id); await Swal.fire('Cotización rechazada', 'Puedes generar una nueva versión o cancelar la orden.', 'success') } catch (error) { Swal.fire('No se pudo rechazar', error.message, 'error') } }
async function cancelOrder() { const { value: reason } = await Swal.fire({ title: 'Cancelar orden', input: 'textarea', inputLabel: 'Motivo obligatorio', showCancelButton: true, confirmButtonText: 'Cancelar orden' }); if (!reason) return; try { await workshopFacade.orders.cancel(selected.value.id, reason); await load(); await openDetail(selected.value.id) } catch (error) { Swal.fire('No se pudo cancelar', error.message, 'error') } }
async function downloadReceipt() { try { await workshopFacade.orders.downloadReceipt(selected.value.id) } catch (error) { Swal.fire('No se pudo descargar', error.message, 'error') } }
async function downloadQuote(id) { try { await workshopFacade.orders.downloadQuote(selected.value.id, id) } catch (error) { Swal.fire('No se pudo descargar', error.message, 'error') } }
function empty() { return { customerId: null, vehicleId: null, workshopId: null, mechanicUserId: null, reportedIssue: '', serviceType: 'REVISION', priority: 'NORMAL', receivedMileage: null, fuelLevel: 'RESERVA', hasJack: false, hasSpareTire: false, damageDents: false, damageScratches: false, damageBrokenGlass: false, damageDamagedHeadlight: false, damageOther: false, damageDetails: '', workDescription: '', belongings: '', generalNotes: '', estimatedDeliveryAt: null } }
function toIsoInstant(value) { const date = new Date(value); if (Number.isNaN(date.getTime())) throw new Error('Indica una fecha y hora estimada de entrega válida.'); return date.toISOString() }
function formatDate(value) { return value ? new Date(value).toLocaleString('es-MX') : 'Pendiente' }
function money(value) { return new Intl.NumberFormat('es-MX', { style: 'currency', currency: 'MXN' }).format(value || 0) }
function photoRule(value) { const files = Array.isArray(value) ? value : value ? [value] : []; return !files.length || files.every((file) => file.size <= 10 * 1024 * 1024) || 'Cada fotografía debe pesar máximo 10 MB' }
</script>

<style scoped>
.checklist-panel { border: 1px solid rgba(var(--v-theme-primary), .22); border-radius: 10px; margin: 16px 0; padding: 14px; }
.checklist-heading { align-items: center; display: flex; gap: 12px; justify-content: space-between; }
.checklist-heading .form-label { margin: 0; }
.checklist-heading small, .empty-checklist, .quote-summary { color: rgba(var(--v-theme-on-surface), .74); }
.empty-checklist { font-size: .9rem; margin: 12px 0 0; }
.checklist-row, .part-row { align-items: center; display: grid; gap: 10px; margin-top: 10px; }
.checklist-row { grid-template-columns: 115px minmax(0, 1fr) auto; }
.part-row { grid-template-columns: minmax(180px, 1.5fr) minmax(100px, .45fr) minmax(135px, .7fr) minmax(220px, 1fr) auto; }
.photo-preview { background: rgb(var(--v-theme-surface-variant)); }
.quote-summary { margin: 4px 0 12px; }
.quote-table { margin-bottom: 12px; overflow-x: auto; }
.quote-table th { white-space: nowrap; }
.quote-table td { min-width: 100px; vertical-align: middle; }
.quote-table td:nth-child(2) { min-width: 190px; }
.quote-amount { font-variant-numeric: tabular-nums; font-weight: 700; text-align: right; white-space: nowrap; }
.quote-totals { display: flex; flex-wrap: wrap; gap: 16px; justify-content: flex-end; margin: 12px 0; }
@media (max-width: 760px) { .checklist-heading, .checklist-row, .part-row { align-items: stretch; display: flex; flex-direction: column; } .checklist-heading { gap: 8px; } }
</style>
