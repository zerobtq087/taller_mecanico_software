const API_URL = import.meta.env.VITE_API_URL || '/api'
let csrfToken = ''

async function request(path, options = {}, skipCsrf = false) {
  const isFormData = options.body instanceof FormData
  const method = (options.method || 'GET').toUpperCase()
  const requiresCsrf = !skipCsrf && !['GET', 'HEAD', 'OPTIONS'].includes(method)
  if (requiresCsrf) {
    await ensureCsrfToken()
  }

  let response
  try {
    response = await send(path, options, isFormData, requiresCsrf)
    if (requiresCsrf && response.status === 403) {
      csrfToken = ''
      await ensureCsrfToken()
      response = await send(path, options, isFormData, requiresCsrf)
    }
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

function send(path, options, isFormData, requiresCsrf) {
  const headers = {
    ...(isFormData ? {} : { 'Content-Type': 'application/json' }),
    ...(requiresCsrf ? csrfHeader() : {}),
    ...options.headers,
  }
  return fetch(`${API_URL}${path}`, { ...options, headers, credentials: 'include' })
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
  verifyLogin(payload) {
    return request('/auth/login/verify', { method: 'POST', body: JSON.stringify(payload) })
  },
  resendLoginCode(email) {
    return request('/auth/login/resend', { method: 'POST', body: JSON.stringify({ email }) })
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
  createServiceOrder(payload, photos) {
    const formData = new FormData()
    formData.append('request', new Blob([JSON.stringify(payload)], { type: 'application/json' }))
    photos.forEach((photo) => formData.append('photos', photo))
    return request('/secretaria/ordenes', { method: 'POST', body: formData })
  },
  listServiceOrders(params = {}) { return request(`/secretaria/ordenes${toQuery(params)}`) },
  getServiceOrder(id) { return request(`/secretaria/ordenes/${id}`) },
  serviceOrderHistory(id) { return request(`/secretaria/ordenes/${id}/historial`) },
  updateServiceOrder(id, payload) { return request(`/secretaria/ordenes/${id}`, { method: 'PUT', body: JSON.stringify(payload) }) },
  assignServiceOrder(id, mechanicUserId) { return request(`/secretaria/ordenes/${id}/asignar`, { method: 'PATCH', body: JSON.stringify({ mechanicUserId }) }) },
  startServiceOrderDiagnosis(id) { return request(`/secretaria/ordenes/${id}/diagnostico`, { method: 'PATCH' }) },
  uploadServiceOrderPhoto(id, photo) { const fd = new FormData(); fd.append('photo', photo); return request(`/secretaria/ordenes/${id}/fotos`, { method: 'POST', body: fd }) },
  serviceOrderPhotoUrl(orderId, photoId) { return `${API_URL}/secretaria/ordenes/${orderId}/fotos/${photoId}` },
  createServiceQuote(id, payload) { return request(`/secretaria/ordenes/${id}/cotizaciones`, { method: 'POST', body: JSON.stringify(payload) }) },
  approveServiceQuote(id) { return request(`/secretaria/ordenes/${id}/cotizaciones/aprobar`, { method: 'PATCH' }) },
  rejectServiceQuote(id, reason) { return request(`/secretaria/ordenes/${id}/cotizaciones/rechazar`, { method: 'PATCH', body: JSON.stringify({ reason }) }) },
  cancelServiceOrder(id, reason) { return request(`/secretaria/ordenes/${id}/cancelar`, { method: 'PATCH', body: JSON.stringify({ reason }) }) },
  deliverServiceOrder(id) { return request(`/secretaria/ordenes/${id}/entregar`, { method: 'PATCH' }) },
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
  saveTechnicianChecklist(orderId, payload) {
    return request(`/tecnico/ordenes/${orderId}/checklist`, { method: 'PUT', body: JSON.stringify(payload) })
  },
  uploadTechnicianChecklistPhoto(orderId, code, photo) {
    const fd = new FormData(); fd.append('photo', photo)
    return request(`/tecnico/ordenes/${orderId}/checklist/${code}/foto`, { method: 'POST', body: fd })
  },
  listClientOrders() {
    return request('/cliente/ordenes')
  },
  approveClientServiceQuote(id) { return request(`/cliente/ordenes/${id}/cotizaciones/aprobar`, { method: 'PATCH' }) },
  rejectClientServiceQuote(id, reason) { return request(`/cliente/ordenes/${id}/cotizaciones/rechazar`, { method: 'PATCH', body: JSON.stringify({ reason }) }) },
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
  if (csrfToken) return
  const csrf = await request('/auth/csrf', { method: 'GET' }, true)
  csrfToken = csrf.token || ''
}

function csrfHeader() {
  return csrfToken ? { 'X-XSRF-TOKEN': csrfToken } : {}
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
