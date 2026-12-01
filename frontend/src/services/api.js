const API_URL = import.meta.env.VITE_API_URL || 'http://localhost:8080/api'

async function request(path, options = {}, skipCsrf = false) {
  const isFormData = options.body instanceof FormData
  const method = (options.method || 'GET').toUpperCase()
  if (!skipCsrf && !['GET', 'HEAD', 'OPTIONS'].includes(method)) {
    await ensureCsrfToken()
  }
  const headers = {
    ...(isFormData ? {} : { 'Content-Type': 'application/json' }),
    ...(!['GET', 'HEAD', 'OPTIONS'].includes(method) ? csrfHeader() : {}),
    ...options.headers,
  }

  let response
  try {
    response = await fetch(`${API_URL}${path}`, {
      ...options,
      headers,
      credentials: 'include',
    })
  } catch (cause) {
    throw new Error(`No se pudo conectar con el backend en ${API_URL}. Verifica que Spring Boot este activo.`)
  }

  if (!response.ok) {
    const contentType = response.headers.get('content-type') || ''
    const body = contentType.includes('application/json')
      ? await response.json().catch(() => ({}))
      : { error: await response.text().catch(() => '') }
    const error = new Error(body.error || `Servicio no disponible (${response.status})`)
    error.status = response.status
    throw error
  }

  return response.json()
}

async function download(path, filename) {
  let response
  try {
    response = await fetch(`${API_URL}${path}`, { credentials: 'include' })
  } catch (cause) {
    throw new Error(`No se pudo conectar con el backend en ${API_URL}. Verifica que Spring Boot este activo.`)
  }
  if (!response.ok) throw new Error(`No se pudo descargar el PDF (${response.status})`)
  const url = URL.createObjectURL(await response.blob())
  const anchor = document.createElement('a')
  anchor.href = url
  anchor.download = filename
  document.body.appendChild(anchor)
  anchor.click()
  anchor.remove()
  URL.revokeObjectURL(url)
}

export const api = {
  login(payload) {
    return request('/auth/login', { method: 'POST', body: JSON.stringify(payload) })
  },
  logout() {
    return request('/auth/logout', { method: 'POST' })
  },
  forgotPassword(payload) {
    return request('/auth/forgot-password', { method: 'POST', body: JSON.stringify(payload) })
  },
  resetPassword(payload) {
    return request('/auth/reset-password', { method: 'POST', body: JSON.stringify(payload) })
  },
  changePassword(payload) {
    return request('/auth/change-password', { method: 'POST', body: JSON.stringify(payload) })
  },
  createUser(payload) {
    return request('/secretaria/users', { method: 'POST', body: JSON.stringify(payload) })
  },
  listUsers(administrative = false, params = {}) {
    return request(`${administrative ? '/admin/users' : '/secretaria/users'}${toQuery(params)}`)
  },
  updateUserRoles(id, roles) {
    return request(`/admin/users/${id}/roles`, { method: 'PATCH', body: JSON.stringify({ roles }) })
  },
  updateUser(id, payload, administrative = false) {
    const base = administrative ? '/admin/users' : '/secretaria/users'
    return request(`${base}/${id}`, { method: 'PATCH', body: JSON.stringify(payload) })
  },
  resetUserPassword(id, payload, administrative = false) {
    const base = administrative ? '/admin/users' : '/secretaria/users'
    return request(`${base}/${id}/password`, { method: 'PATCH', body: JSON.stringify(payload) })
  },
  listCustomers(params = {}) {
    return request(`/secretaria/clientes${toQuery(params)}`)
  },
  findActiveTransferCandidates(search = '') {
    return request(`/secretaria/clientes/activos${toQuery({ search })}`)
  },
  createCustomer(payload, photo) {
    return request('/secretaria/clientes', { method: 'POST', body: toJsonPhotoFormData(payload, photo) })
  },
  updateCustomer(id, payload, photo) {
    return request(`/secretaria/clientes/${id}`, { method: 'PUT', body: toJsonPhotoFormData(payload, photo) })
  },
  suspendCustomer(id) {
    return request(`/secretaria/clientes/${id}/suspender`, { method: 'PATCH' })
  },
  enableCustomer(id) {
    return request(`/secretaria/clientes/${id}/habilitar`, { method: 'PATCH' })
  },
  linkCustomerPortalUser(id, userId) {
    return request(`/secretaria/clientes/${id}/portal-user`, { method: 'PATCH', body: JSON.stringify({ userId }) })
  },
  createServiceOrder(payload) {
    return request('/secretaria/ordenes', { method: 'POST', body: JSON.stringify(payload) })
  },
  listServiceOrders(params = {}) { return request(`/secretaria/ordenes${toQuery(params)}`) },
  getServiceOrder(id) { return request(`/secretaria/ordenes/${id}`) },
  serviceOrderHistory(id) { return request(`/secretaria/ordenes/${id}/historial`) },
  updateServiceOrder(id, payload) { return request(`/secretaria/ordenes/${id}`, { method: 'PUT', body: JSON.stringify(payload) }) },
  assignServiceOrder(id, mechanicUserId) { return request(`/secretaria/ordenes/${id}/asignar`, { method: 'PATCH', body: JSON.stringify({ mechanicUserId }) }) },
  startServiceOrderDiagnosis(id) { return request(`/secretaria/ordenes/${id}/diagnostico`, { method: 'PATCH' }) },
  uploadServiceOrderPhoto(id, photo) { const fd = new FormData(); fd.append('photo', photo); return request(`/secretaria/ordenes/${id}/fotos`, { method: 'POST', body: fd }) },
  createServiceQuote(id, payload) { return request(`/secretaria/ordenes/${id}/cotizaciones`, { method: 'POST', body: JSON.stringify(payload) }) },
  cancelServiceOrder(id, reason) { return request(`/secretaria/ordenes/${id}/cancelar`, { method: 'PATCH', body: JSON.stringify({ reason }) }) },
  downloadServiceOrderReceipt(id) { return download(`/secretaria/ordenes/${id}/comprobante.pdf`, `comprobante-${id}.pdf`) },
  downloadServiceQuote(id, quoteId) { return download(`/secretaria/ordenes/${id}/cotizaciones/${quoteId}.pdf`, `cotizacion-${quoteId}.pdf`) },
  listTechnicianOrders() {
    return request('/tecnico/ordenes')
  },
  updateTechnicianOrderStatus(id, payload) {
    return request(`/tecnico/ordenes/${id}/estatus`, { method: 'PATCH', body: JSON.stringify(payload) })
  },
  addTechnicianFault(id, payload) {
    return request(`/tecnico/ordenes/${id}/fallas`, { method: 'POST', body: JSON.stringify(payload) })
  },
  updateTechnicianFault(orderId, faultId, payload) {
    return request(`/tecnico/ordenes/${orderId}/fallas/${faultId}`, { method: 'PATCH', body: JSON.stringify(payload) })
  },
  listClientOrders() {
    return request('/cliente/ordenes')
  },
  listCustomerVehicles(customerId) {
    return request(`/secretaria/clientes/${customerId}/vehiculos`)
  },
  lookupVehicle(params) {
    return request(`/secretaria/vehiculos/consulta${toQuery(params)}`)
  },
  createCustomerVehicle(customerId, payload) {
    return request(`/secretaria/clientes/${customerId}/vehiculos`, { method: 'POST', body: JSON.stringify(payload) })
  },
  updateCustomerVehicle(customerId, vehicleId, payload) {
    return request(`/secretaria/clientes/${customerId}/vehiculos/${vehicleId}`, { method: 'PUT', body: JSON.stringify(payload) })
  },
  deactivateCustomerVehicle(customerId, vehicleId, payload) {
    return request(`/secretaria/clientes/${customerId}/vehiculos/${vehicleId}/desactivar`, { method: 'PATCH', body: JSON.stringify(payload) })
  },
  activateCustomerVehicle(customerId, vehicleId, payload) {
    return request(`/secretaria/clientes/${customerId}/vehiculos/${vehicleId}/activar`, { method: 'PATCH', body: JSON.stringify(payload) })
  },
  transferCustomerVehicle(customerId, vehicleId, payload) {
    return request(`/secretaria/clientes/${customerId}/vehiculos/${vehicleId}/transferir`, { method: 'PATCH', body: JSON.stringify(payload) })
  },
  listVehicleOwnershipHistory(customerId, vehicleId) {
    return request(`/secretaria/clientes/${customerId}/vehiculos/${vehicleId}/historial-propietarios`)
  },
  listVehicleAuditHistory(customerId, vehicleId) {
    return request(`/secretaria/clientes/${customerId}/vehiculos/${vehicleId}/historial-auditoria`)
  },
  listStatuses() {
    return request('/admin/estatus')
  },
  createStatus(payload) {
    return request('/admin/estatus', { method: 'POST', body: JSON.stringify(payload) })
  },
  updateStatus(id, payload) {
    return request(`/admin/estatus/${id}`, { method: 'PUT', body: JSON.stringify(payload) })
  },
  cancelStatus(id) {
    return request(`/admin/estatus/${id}`, { method: 'DELETE' })
  },
  searchVehicleMakes(q = '') {
    return request(`/catalogos/vehiculos/marcas${toQuery({ q })}`)
  },
  searchVehicleModels(make, q = '') {
    return request(`/catalogos/vehiculos/modelos${toQuery({ make, q })}`)
  },
  searchVehicleVersions(make, model, q = '') {
    return request(`/catalogos/vehiculos/versiones${toQuery({ make, model, q })}`)
  },
  listWorkshops() {
    return request('/talleres')
  },
  createWorkshop(payload, photo) {
    return request('/talleres', { method: 'POST', body: toJsonPhotoFormData(payload, photo) })
  },
  updateWorkshop(id, payload, photo) {
    return request(`/talleres/${id}`, { method: 'PUT', body: toJsonPhotoFormData(payload, photo) })
  },
  lookupPostalCode(postalCode) {
    return request(`/catalogos/codigos-postales/${encodeURIComponent(postalCode)}`)
  },
  listPostalStates() {
    return request('/catalogos/codigos-postales/estados')
  },
  listPostalMunicipalities(state) {
    return request(`/catalogos/codigos-postales/municipios${toQuery({ state })}`)
  },
  listPostalSettlements(state, municipality) {
    return request(`/catalogos/codigos-postales/colonias${toQuery({ state, municipality })}`)
  },
  lookupPostalSelection(state, municipality, settlement) {
    return request(`/catalogos/codigos-postales/buscar${toQuery({ state, municipality, settlement })}`)
  },
}

async function ensureCsrfToken() {
  if (readCookie('XSRF-TOKEN')) return
  await request('/auth/csrf', { method: 'GET' }, true)
}

function csrfHeader() {
  const token = readCookie('XSRF-TOKEN')
  return token ? { 'X-XSRF-TOKEN': token } : {}
}

function readCookie(name) {
  const prefix = `${encodeURIComponent(name)}=`
  return document.cookie
    .split('; ')
    .find((cookie) => cookie.startsWith(prefix))
    ?.slice(prefix.length) || ''
}

function toQuery(params) {
  const query = new URLSearchParams()
  Object.entries(params).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') {
      query.set(key, value)
    }
  })
  const text = query.toString()
  return text ? `?${text}` : ''
}

function toJsonPhotoFormData(payload, photo) {
  const formData = new FormData()
  formData.append('request', new Blob([JSON.stringify(payload)], { type: 'application/json' }))
  if (photo) formData.append('photo', photo)
  return formData
}
