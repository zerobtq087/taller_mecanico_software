import { api } from '../services/api'

export const workshopFacade = {
  auth: {
    login(payload) {
      return api.login(payload)
    },
    verifyLogin(payload) { return api.verifyLogin(payload) },
    resendLoginCode(email) { return api.resendLoginCode(email) },
    logout() {
      return api.logout()
    },
    forgotPassword(payload) {
      return api.forgotPassword(payload)
    },
    resetPassword(payload) {
      return api.resetPassword(payload)
    },
    changePassword(payload) {
      return api.changePassword(payload)
    },
  },
  users: {
    create(payload) {
      return api.createUser(payload)
    },
    list(administrative, params) {
      return api.listUsers(administrative, params)
    },
    updateRoles(id, roles) {
      return api.updateUserRoles(id, roles)
    },
    update(id, payload, administrative) {
      return api.updateUser(id, payload, administrative)
    },
    resetPassword(id, payload, administrative) {
      return api.resetUserPassword(id, payload, administrative)
    },
  },
  customers: {
    register(payload, photo) {
      return api.createCustomer(payload, photo)
    },
    update(id, payload, photo) {
      return api.updateCustomer(id, payload, photo)
    },
    suspend(id) {
      return api.suspendCustomer(id)
    },
    enable(id) {
      return api.enableCustomer(id)
    },
    linkPortalUser(id, userId) {
      return api.linkCustomerPortalUser(id, userId)
    },
    list(params) {
      return api.listCustomers(params)
    },
    activeTransferCandidates(search) {
      return api.findActiveTransferCandidates(search)
    },
    vehicles(customerId) {
      return api.listCustomerVehicles(customerId)
    },
    lookupVehicle(params) {
      return api.lookupVehicle(params)
    },
    createVehicle(customerId, payload) {
      return api.createCustomerVehicle(customerId, payload)
    },
    updateVehicle(customerId, vehicleId, payload) {
      return api.updateCustomerVehicle(customerId, vehicleId, payload)
    },
    deactivateVehicle(customerId, vehicleId, payload) {
      return api.deactivateCustomerVehicle(customerId, vehicleId, payload)
    },
    activateVehicle(customerId, vehicleId, payload) {
      return api.activateCustomerVehicle(customerId, vehicleId, payload)
    },
    transferVehicle(customerId, vehicleId, payload) {
      return api.transferCustomerVehicle(customerId, vehicleId, payload)
    },
    vehicleOwnershipHistory(customerId, vehicleId) {
      return api.listVehicleOwnershipHistory(customerId, vehicleId)
    },
    vehicleAuditHistory(customerId, vehicleId) {
      return api.listVehicleAuditHistory(customerId, vehicleId)
    },
  },
  orders: {
    create(payload, photos) { return api.createServiceOrder(payload, photos) },
    list(params) { return api.listServiceOrders(params) },
    get(id) { return api.getServiceOrder(id) },
    history(id) { return api.serviceOrderHistory(id) },
    update(id, payload) { return api.updateServiceOrder(id, payload) },
    assign(id, mechanicUserId) { return api.assignServiceOrder(id, mechanicUserId) },
    startDiagnosis(id) { return api.startServiceOrderDiagnosis(id) },
    uploadPhoto(id, photo) { return api.uploadServiceOrderPhoto(id, photo) },
    photoUrl(orderId, photoId) { return api.serviceOrderPhotoUrl(orderId, photoId) },
    createQuote(id, payload) { return api.createServiceQuote(id, payload) },
    approveQuote(id) { return api.approveServiceQuote(id) },
    rejectQuote(id, reason) { return api.rejectServiceQuote(id, reason) },
    cancel(id, reason) { return api.cancelServiceOrder(id, reason) },
    deliver(id) { return api.deliverServiceOrder(id) },
    downloadReceipt(id) { return api.downloadServiceOrderReceipt(id) },
    downloadQuote(id, quoteId) { return api.downloadServiceQuote(id, quoteId) },
    technicianList() { return api.listTechnicianOrders() },
    updateStatus(id, payload) { return api.updateTechnicianOrderStatus(id, payload) },
    addFault(id, payload) { return api.addTechnicianFault(id, payload) },
    updateFault(orderId, faultId, payload) { return api.updateTechnicianFault(orderId, faultId, payload) },
    saveChecklist(orderId, payload) { return api.saveTechnicianChecklist(orderId, payload) },
    uploadChecklistPhoto(orderId, code, photo) { return api.uploadTechnicianChecklistPhoto(orderId, code, photo) },
    clientList() { return api.listClientOrders() },
    clientApproveQuote(id) { return api.approveClientServiceQuote(id) },
    clientRejectQuote(id, reason) { return api.rejectClientServiceQuote(id, reason) },
  },
  statuses: {
    list() {
      return api.listStatuses()
    },
    create(payload) {
      return api.createStatus(payload)
    },
    update(id, payload) {
      return api.updateStatus(id, payload)
    },
    cancel(id) {
      return api.cancelStatus(id)
    },
  },
  workshops: {
    list() {
      return api.listWorkshops()
    },
    create(payload, photo) {
      return api.createWorkshop(payload, photo)
    },
    update(id, payload, photo) {
      return api.updateWorkshop(id, payload, photo)
    },
  },
  postalCatalog: {
    lookup(postalCode) {
      return api.lookupPostalCode(postalCode)
    },
    states() {
      return api.listPostalStates()
    },
    municipalities(state) {
      return api.listPostalMunicipalities(state)
    },
    settlements(state, municipality) {
      return api.listPostalSettlements(state, municipality)
    },
    lookupSelection(state, municipality, settlement) {
      return api.lookupPostalSelection(state, municipality, settlement)
    },
  },
  vehicleCatalog: {
    makes(query) {
      return api.searchVehicleMakes(query)
    },
    models(make, query) {
      return api.searchVehicleModels(make, query)
    },
    versions(make, model, query) {
      return api.searchVehicleVersions(make, model, query)
    },
  },
}
