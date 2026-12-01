<template>
  <div class="module-stack">
    <div class="module-toolbar">
      <div>
        <p class="eyebrow">Usuarios</p>
        <h3>Alta y administracion de cuentas</h3>
      </div>
      <v-btn color="primary" prepend-icon="mdi-account-plus" @click="openCreate">Nuevo usuario</v-btn>
    </div>

    <v-alert v-if="!canAdminUsers" color="secondary" variant="tonal" density="compact">
      Puedes administrar cuentas operativas, pero no asignar ni modificar el rol GERENTE.
    </v-alert>

    <v-data-table-server
      v-model:items-per-page="table.itemsPerPage"
      :headers="headers"
      :items="users"
      :items-length="table.totalItems"
      :loading="loading"
      item-value="id"
      class="data-table users-table"
      @update:options="loadUsers"
    >
      <template #item.roles="{ item }">
        <div class="chip-row">
          <v-chip v-for="role in item.roles" :key="role" size="small" color="primary" variant="tonal">
            {{ role }}
          </v-chip>
        </div>
      </template>
      <template #item.enabled="{ item }">
        <v-chip :color="item.enabled ? 'success' : 'warning'" size="small">
          {{ item.enabled ? 'Activo' : 'Inactivo' }}
        </v-chip>
      </template>
      <template #item.createdAt="{ item }">
        {{ formatDate(item.createdAt) }}
      </template>
      <template #item.actions="{ item }">
        <div class="user-actions">
          <v-tooltip text="Editar usuario" location="top"><template #activator="{ props }"><v-btn v-bind="props" icon="mdi-account-edit" size="small" variant="text" aria-label="Editar usuario" @click="openRoles(item)" /></template></v-tooltip>
          <v-tooltip text="Restablecer contraseña" location="top"><template #activator="{ props }"><v-btn v-bind="props" icon="mdi-lock-reset" size="small" variant="text" color="warning" aria-label="Restablecer contraseña" @click="openPassword(item)" /></template></v-tooltip>
        </div>
      </template>
    </v-data-table-server>

    <v-dialog v-model="createDialog" max-width="760" aria-label="Formulario de usuario">
      <v-card class="dialog-card dialog-card--form">
        <v-card-title>Nuevo usuario</v-card-title>
        <v-card-text>
          <v-form class="data-form" @submit.prevent="createUser">
            <v-text-field v-model="form.name" label="Nombre completo *" prepend-inner-icon="mdi-account" />
            <v-text-field v-model="form.email" label="Correo *" type="email" prepend-inner-icon="mdi-email" />
            <v-text-field
              v-model="form.password"
              label="Contrasena temporal *"
              type="password"
              prepend-inner-icon="mdi-lock-check"
            />
            <v-select v-model="form.roles" :items="availableRoles" label="Roles *" multiple chips />
            <div class="dialog-actions">
              <v-btn variant="text" @click="createDialog = false">Cancelar</v-btn>
              <v-btn color="primary" type="submit" :loading="saving">Crear usuario</v-btn>
            </div>
          </v-form>
        </v-card-text>
      </v-card>
    </v-dialog>

    <v-dialog v-model="rolesDialog" max-width="640" aria-label="Edición de roles de usuario">
      <v-card class="dialog-card dialog-card--form">
        <v-card-title>Editar usuario</v-card-title>
        <v-card-text>
          <div class="user-detail-grid">
            <span>ID</span><strong>{{ selectedUser?.id }}</strong>
            <span>Nombre</span><strong>{{ selectedUser?.name }}</strong>
            <span>Correo</span><strong>{{ selectedUser?.email }}</strong>
            <span>Creado</span><strong>{{ formatDate(selectedUser?.createdAt) }}</strong>
          </div>
          <v-text-field v-model="roleForm.name" class="mt-4" label="Nombre completo" />
          <v-text-field v-model="roleForm.email" label="Correo" type="email" />
          <v-select v-model="roleForm.roles" :items="availableRoles" label="Roles" multiple chips />
          <v-switch v-model="roleForm.enabled" color="success" label="Cuenta activa" inset />
          <div class="dialog-actions mt-4">
            <v-btn variant="text" @click="rolesDialog = false">Cancelar</v-btn>
            <v-btn color="primary" :loading="saving" @click="saveRoles">Guardar usuario</v-btn>
          </div>
        </v-card-text>
      </v-card>
    </v-dialog>

    <v-dialog v-model="passwordDialog" max-width="520" aria-label="Restablecer contraseña de usuario">
      <v-card class="dialog-card dialog-card--form">
        <v-card-title>Restablecer contraseña</v-card-title>
        <v-card-text><v-form class="data-form" @submit.prevent="savePassword"><p>{{ selectedUser?.name }}</p><v-text-field v-model="passwordForm.newPassword" label="Nueva contraseña temporal" type="password" /><div class="dialog-actions"><v-btn variant="text" @click="passwordDialog = false">Cancelar</v-btn><v-btn color="primary" type="submit" :loading="saving">Actualizar contraseña</v-btn></div></v-form></v-card-text>
      </v-card>
    </v-dialog>
  </div>
</template>

<script setup>
import Swal from 'sweetalert2'
import { computed, onMounted, reactive, ref } from 'vue'
import { workshopFacade } from '../facades/workshopFacade'

const props = defineProps({
  canAdminUsers: { type: Boolean, default: false },
})

const headers = [
  { title: 'ID', key: 'id', sortable: true },
  { title: 'Nombre', key: 'name', sortable: true },
  { title: 'Correo', key: 'email', sortable: true },
  { title: 'Roles', key: 'roles', sortable: false },
  { title: 'Estado', key: 'enabled', sortable: true },
  { title: 'Creado', key: 'createdAt', sortable: true },
  { title: '', key: 'actions', sortable: false },
]

const managerRoles = ['GERENTE', 'SECRETARIO', 'RECEPCIONISTA', 'AUXILIAR', 'MECANICO', 'CLIENTE']
const availableRoles = computed(() => (props.canAdminUsers ? managerRoles : ['SECRETARIO', 'RECEPCIONISTA', 'AUXILIAR', 'MECANICO', 'CLIENTE']))

const users = ref([])
const loading = ref(false)
const saving = ref(false)
const createDialog = ref(false)
const rolesDialog = ref(false)
const passwordDialog = ref(false)
const selectedUser = ref(null)
const form = reactive(emptyForm())
const roleForm = reactive({ name: '', email: '', roles: [], enabled: true })
const passwordForm = reactive({ newPassword: '' })
const table = reactive({ page: 1, itemsPerPage: 10, sortBy: [], totalItems: 0 })

onMounted(loadUsers)

async function loadUsers(options = table) {
  table.page = options.page || 1
  table.itemsPerPage = options.itemsPerPage || 10
  table.sortBy = options.sortBy || []
  const sort = table.sortBy[0] || {}
  loading.value = true
  try {
    const response = await workshopFacade.users.list(props.canAdminUsers, {
      page: table.page - 1,
      size: table.itemsPerPage,
      sortBy: sort.key || 'id',
      direction: sort.order || 'asc',
    })
    users.value = response.content || []
    table.totalItems = response.totalElements || 0
  } finally {
    loading.value = false
  }
}

function openCreate() {
  Object.assign(form, emptyForm())
  createDialog.value = true
}

async function createUser() {
  try {
    validateUserForm()
    saving.value = true
    const created = await workshopFacade.users.create({
      ...form,
      email: form.email.trim().toLowerCase(),
    })
    await Swal.fire({
      title: 'Usuario registrado',
      text: `${created.name} fue dado de alta correctamente.`,
      icon: 'success',
    })
    createDialog.value = false
    await loadUsers()
  } catch (error) {
    await Swal.fire({
      title: 'No se pudo registrar',
      text: error.message,
      icon: 'error',
    })
  } finally {
    saving.value = false
  }
}

function openRoles(user) {
  selectedUser.value = user
  roleForm.name = user.name
  roleForm.email = user.email
  roleForm.roles = [...(user.roles || [])]
  roleForm.enabled = user.enabled
  rolesDialog.value = true
}

async function saveRoles() {
  try {
    if (!roleForm.name.trim()) throw new Error('El nombre es obligatorio.')
    if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(roleForm.email)) throw new Error('El correo no tiene un formato válido.')
    if (!roleForm.roles.length) throw new Error('Selecciona al menos un rol.')
    saving.value = true
    await workshopFacade.users.update(selectedUser.value.id, { ...roleForm, email: roleForm.email.trim().toLowerCase() }, props.canAdminUsers)
    await Swal.fire('Usuario actualizado', 'Los datos y permisos autorizados fueron actualizados.', 'success')
    rolesDialog.value = false
    await loadUsers()
  } catch (error) {
    await Swal.fire('No se pudo actualizar el usuario', error.message, 'error')
  } finally {
    saving.value = false
  }
}

function validateUserForm() {
  if (!form.name.trim()) throw new Error('El nombre completo es obligatorio.')
  if (!/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(form.email)) throw new Error('El correo del usuario no tiene un formato valido.')
  if (!form.password || form.password.length < 12) throw new Error('La contraseña temporal debe tener al menos 12 caracteres.')
  if (!form.roles.length) throw new Error('Selecciona al menos un rol.')
}

function openPassword(user) {
  selectedUser.value = user
  passwordForm.newPassword = ''
  passwordDialog.value = true
}

async function savePassword() {
  try {
    if (!passwordForm.newPassword || passwordForm.newPassword.length < 12) throw new Error('La contraseña debe tener al menos 12 caracteres.')
    saving.value = true
    await workshopFacade.users.resetPassword(selectedUser.value.id, { newPassword: passwordForm.newPassword }, props.canAdminUsers)
    passwordDialog.value = false
    await Swal.fire('Contraseña actualizada', 'Las sesiones previas del usuario fueron invalidadas.', 'success')
  } catch (error) {
    await Swal.fire('No se pudo restablecer', error.message, 'error')
  } finally {
    saving.value = false
  }
}

function emptyForm() {
  return { name: '', email: '', password: '', roles: ['AUXILIAR'] }
}

function formatDate(value) {
  return value ? new Date(value).toLocaleString('es-MX') : 'Sin dato'
}
</script>
