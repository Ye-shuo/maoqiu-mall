import { ref, computed } from 'vue'
import { defineStore } from 'pinia'
import * as petApi from '../api/pet'
import type { PetDetail, PetForm, Reminder } from '../api/pet'

export const usePetStore = defineStore('pet', () => {
  const pets = ref<PetDetail[]>([])
  const reminders = ref<Reminder[]>([])
  const loading = ref(false)
  const loaded = ref(false)

  const unreadCount = computed(() => reminders.value.filter((r) => r.status === 0).length)

  async function loadPets(force = false) {
    if (loaded.value && !force) return
    loading.value = true
    try {
      pets.value = await petApi.getPets()
      loaded.value = true
    } catch (e) {
      console.error('加载宠物档案失败', e)
    } finally {
      loading.value = false
    }
  }

  async function loadReminders() {
    try {
      reminders.value = await petApi.getReminders()
    } catch (e) {
      console.error('加载提醒失败', e)
    }
  }

  async function create(form: PetForm) {
    const pet = await petApi.createPet(form)
    pets.value = [pet, ...pets.value]
    return pet
  }

  async function update(id: number, form: PetForm) {
    const pet = await petApi.updatePet(id, form)
    const idx = pets.value.findIndex((p) => p.id === id)
    if (idx !== -1) pets.value[idx] = pet
    return pet
  }

  async function remove(id: number) {
    await petApi.deletePet(id)
    pets.value = pets.value.filter((p) => p.id !== id)
    reminders.value = reminders.value.filter((r) => r.petId !== id)
  }

  async function markRead(id: number) {
    await petApi.readReminder(id)
    const r = reminders.value.find((x) => x.id === id)
    if (r) r.status = 1
  }

  async function markAllRead() {
    await petApi.readAllReminders()
    reminders.value.forEach((r) => { r.status = 1 })
  }

  return {
    pets, reminders, loading, loaded, unreadCount,
    loadPets, loadReminders, create, update, remove, markRead, markAllRead,
  }
})
