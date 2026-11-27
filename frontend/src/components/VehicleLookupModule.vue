<template>
  <div class="module-stack vehicle-lookup">
    <div class="module-toolbar lookup-heading">
      <div>
        <p class="eyebrow">Consulta operativa</p>
        <h3>Buscar vehículo</h3>
        <p class="lookup-intro">Localiza la unidad por su identificador único y consulta a su propietario y talleres asociados.</p>
      </div>
    </div>

    <v-card class="panel-card lookup-search-card" elevation="0">
      <v-card-text>
        <v-btn-toggle v-model="searchType" color="primary" mandatory divided class="lookup-mode" aria-label="Tipo de búsqueda de vehículo">
          <v-btn value="vin" prepend-icon="mdi-barcode-scan">VIN</v-btn>
          <v-btn value="plate" prepend-icon="mdi-card-search-outline">Placas</v-btn>
        </v-btn-toggle>

        <v-form @submit.prevent="lookupVehicle">
          <div class="lookup-form-grid">
            <v-text-field
              v-model="searchValue"
              :label="searchType === 'vin' ? 'VIN (17 caracteres)' : 'Placas'"
              :maxlength="searchType === 'vin' ? 17 : 10"
              :hint="searchType === 'vin' ? 'Sin I, O ni Q.' : 'De 5 a 10 letras, números o guiones.'"
              :error="Boolean(fieldError)"
              :error-messages="fieldError ? [fieldError] : []"
              persistent-hint
              @input="normalizeSearchValue"
            />
            <v-btn class="lookup-submit" color="primary" prepend-icon="mdi-magnify" type="submit" :loading="loading">
              Consultar
            </v-btn>
          </div>
        </v-form>

        <v-alert v-if="message" :type="messageType" variant="tonal" class="mt-4" role="status">
          {{ message }}
        </v-alert>
      </v-card-text>
    </v-card>

    <template v-if="vehicle">
      <div class="lookup-results-grid">
        <v-card class="panel-card lookup-result-card vehicle-result" elevation="0">
          <v-icon icon="mdi-car-info" color="primary" size="30" />
          <strong>Datos del vehículo</strong>
          <span><b>Placas:</b> {{ vehicle.plate }}</span>
          <span><b>VIN:</b> {{ vehicle.vin }}</span>
          <span><b>Marca y modelo:</b> {{ vehicle.make }} {{ vehicle.model }}</span>
          <span><b>Año / versión:</b> {{ vehicle.year }} · {{ vehicle.version }}</span>
          <span><b>Color:</b> {{ vehicle.color }}</span>
          <span><b>Serie:</b> {{ vehicle.serialNumber }}</span>
          <v-chip :color="vehicle.status === 'ACTIVO' ? 'success' : 'warning'" size="small">
            {{ vehicle.status }}
          </v-chip>
        </v-card>

        <v-card class="panel-card lookup-result-card owner-result" elevation="0">
          <v-icon icon="mdi-account" color="secondary" size="30" />
          <strong>Cliente propietario</strong>
          <span><b>Nombre:</b> {{ vehicle.customer.fullName }}</span>
          <v-chip :color="vehicle.customer.status === 'ACTIVO' ? 'success' : 'warning'" size="small">
            {{ vehicle.customer.status }}
          </v-chip>
        </v-card>

        <v-card class="panel-card lookup-result-card workshops-result" elevation="0">
          <v-icon icon="mdi-garage" color="info" size="30" />
          <strong>Talleres asociados al cliente</strong>
          <v-chip v-for="workshop in vehicle.workshops" :key="workshop.id" color="secondary" variant="tonal" size="small">
            {{ workshop.name }}
          </v-chip>
          <span v-if="!vehicle.workshops.length">El cliente no tiene talleres asociados.</span>
        </v-card>
      </div>
    </template>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { workshopFacade } from '../facades/workshopFacade'

const vinRegex = /^[A-HJ-NPR-Z0-9]{17}$/
const plateRegex = /^[A-Z0-9-]{5,10}$/

const searchType = ref('vin')
const searchValue = ref('')
const vehicle = ref(null)
const loading = ref(false)
const message = ref('')
const messageType = ref('info')
const fieldError = ref('')

const normalizedValue = computed(() => searchValue.value.trim().replace(/\s+/g, '').toUpperCase())

watch(searchType, () => {
  searchValue.value = ''
  vehicle.value = null
  message.value = ''
  fieldError.value = ''
})

function normalizeSearchValue() {
  searchValue.value = normalizedValue.value
}

async function lookupVehicle() {
  vehicle.value = null
  message.value = ''
  fieldError.value = ''
  const value = normalizedValue.value
  const valid = searchType.value === 'vin' ? vinRegex.test(value) : plateRegex.test(value)
  if (!valid) {
    messageType.value = 'warning'
    message.value = searchType.value === 'vin'
      ? 'Captura un VIN válido de 17 caracteres, sin I, O ni Q.'
      : 'Captura placas válidas: de 5 a 10 letras, números o guiones.'
    fieldError.value = message.value
    return
  }

  loading.value = true
  try {
    vehicle.value = await workshopFacade.customers.lookupVehicle({ [searchType.value]: value })
    messageType.value = 'success'
    message.value = 'Vehículo localizado correctamente.'
  } catch (error) {
    messageType.value = error.status === 404 ? 'info' : 'error'
    message.value = error.message
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.vehicle-lookup {
  width: min(100%, 1180px);
  margin-inline: auto;
}

.lookup-heading {
  align-items: flex-start;
}

.lookup-intro {
  max-width: 680px;
  margin: 6px 0 0;
  color: var(--muted);
  font-size: 0.92rem;
  line-height: 1.5;
}

.lookup-search-card {
  min-height: auto;
  padding: 0;
}

.lookup-search-card :deep(.v-card-text) {
  padding: 22px;
}

.lookup-mode {
  margin-bottom: 18px;
}

.lookup-form-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  align-items: start;
  gap: 14px;
}

.lookup-submit {
  min-height: 42px;
  margin-top: 2px;
}

.lookup-results-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 14px;
}

.lookup-result-card {
  min-height: 260px;
}

.lookup-result-card span {
  line-height: 1.45;
  overflow-wrap: anywhere;
}

.workshops-result :deep(.v-chip) {
  justify-self: start;
}

@media (max-width: 900px) {
  .lookup-form-grid,
  .lookup-results-grid {
    grid-template-columns: 1fr;
  }

  .lookup-submit {
    width: 100%;
    margin-top: 0;
  }

  .lookup-result-card {
    min-height: auto;
  }
}
</style>
