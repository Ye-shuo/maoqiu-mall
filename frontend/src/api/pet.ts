// ============================================================
// 宠物档案 / 疫苗记录 / 站内提醒 API
// 路径前缀 /api 由 axios 实例的 baseURL 提供
// ============================================================

import request from './request'

export interface PetForm {
  id?: number
  name: string
  species: string
  breed: string
  gender: number
  birthday: string
  weight: number | null
  sterilized: number
  avatar: string
  remark: string
}

export interface PetVaccine {
  id?: number
  petId?: number
  type: string
  name: string
  doneDate: string
  nextDate: string
  hospital: string
  remark: string
}

export interface PetDetail extends PetForm {
  ageMonth?: number
  lifeStage?: string
  vaccines: PetVaccine[]
  vaccineCount?: number
  nextDate?: string
  nextType?: string
}

export interface Reminder {
  id: number
  petId: number
  type: string
  title: string
  content: string
  remindDate: string
  status: number
}

export function getPets(): Promise<PetDetail[]> {
  return request.get('/pets')
}

export function getPet(id: number): Promise<PetDetail> {
  return request.get('/pets/' + id)
}

export function createPet(data: PetForm): Promise<PetDetail> {
  return request.post('/pets', data)
}

export function updatePet(id: number, data: PetForm): Promise<PetDetail> {
  return request.put('/pets/' + id, data)
}

export function deletePet(id: number): Promise<void> {
  return request.delete('/pets/' + id)
}

export function getVaccines(petId: number): Promise<PetVaccine[]> {
  return request.get('/pets/' + petId + '/vaccines')
}

export function addVaccine(petId: number, data: PetVaccine): Promise<PetVaccine> {
  return request.post('/pets/' + petId + '/vaccines', data)
}

export function deleteVaccine(id: number): Promise<void> {
  return request.delete('/pets/vaccines/' + id)
}

export function getReminders(): Promise<Reminder[]> {
  return request.get('/reminders')
}

export function getUnreadCount(): Promise<number> {
  return request.get('/reminders/unread-count')
}

export function readReminder(id: number): Promise<void> {
  return request.put('/reminders/' + id + '/read')
}

export function readAllReminders(): Promise<void> {
  return request.put('/reminders/read-all')
}
