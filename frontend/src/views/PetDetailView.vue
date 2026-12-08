<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePetStore } from '@/stores/pet'
import PetFormDialog from '@/components/PetFormDialog.vue'
import { addVaccine, deleteVaccine, deletePet, getPet } from '@/api/pet'
import type { PetDetail, PetVaccine } from '@/api/pet'

const route = useRoute()
const router = useRouter()
const store = usePetStore()

const pet = ref<PetDetail | null>(null)
const loading = ref(true)
const editVisible = ref(false)
const vaccineVisible = ref(false)
const saving = ref(false)

const emptyVaccine = (): PetVaccine => ({
  type: '疫苗', name: '', doneDate: '', nextDate: '', hospital: '', remark: '',
})
const vaccineForm = ref<PetVaccine>(emptyVaccine())

const petId = computed(() => Number(route.params.id))

const reminders = computed(() =>
  store.reminders.filter((r) => r.petId === petId.value)
)

async function load() {
  loading.value = true
  try {
    pet.value = await getPet(petId.value)
  } catch (e: any) {
    ElMessage.error(e?.message || '加载失败')
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await load()
  await store.loadReminders()
})

function ageText() {
  const m = pet.value?.ageMonth
  if (m == null) return '年龄未知'
  if (m < 12) return m + ' 个月'
  return Math.floor(m / 12) + ' 岁 ' + (m % 12) + ' 个月'
}

function openVaccine() {
  vaccineForm.value = emptyVaccine()
  vaccineVisible.value = true
}

async function submitVaccine() {
  if (!vaccineForm.value.name.trim()) {
    ElMessage.warning('请填写项目名称')
    return
  }
  saving.value = true
  try {
    await addVaccine(petId.value, vaccineForm.value)
    ElMessage.success('已添加记录')
    vaccineVisible.value = false
    await load()
  } catch (e: any) {
    ElMessage.error(e?.message || '保存失败')
  } finally {
    saving.value = false
  }
}

async function removeVaccine(v: PetVaccine) {
  try {
    await ElMessageBox.confirm('确定删除这条记录吗？', '删除记录', { type: 'warning' })
    await deleteVaccine(v.id as number)
    ElMessage.success('已删除')
    await load()
  } catch {
    // 取消
  }
}

async function removePet() {
  try {
    await ElMessageBox.confirm('删除后档案、疫苗记录和提醒都会消失，确定吗？', '删除宠物', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '再想想',
    })
    await deletePet(petId.value)
    await store.loadPets(true)
    ElMessage.success('已删除')
    router.push('/pets')
  } catch {
    // 取消
  }
}
</script>

<template>
  <div class="detail-page container">
    <el-button link class="back" @click="router.push('/pets')">← 返回我的宠物</el-button>

    <div v-if="loading" class="loading">加载中…</div>

    <template v-else-if="pet">
      <div class="profile">
        <img v-if="pet.avatar" :src="pet.avatar" class="avatar" alt="" />
        <div v-else class="avatar avatar--text">{{ pet.name.slice(0, 1) }}</div>
        <div class="profile-main">
          <h1>{{ pet.name }}
            <el-tag size="small" effect="plain">{{ pet.species }}</el-tag>
            <el-tag size="small" type="success" effect="plain">{{ pet.lifeStage }}</el-tag>
          </h1>
          <p>{{ pet.breed || '品种未填写' }} · {{ ageText() }} · {{ pet.weight ? pet.weight + ' kg' : '体重未知' }}</p>
          <p class="remark" v-if="pet.remark">备注：{{ pet.remark }}</p>
        </div>
        <div class="profile-actions">
          <el-button @click="editVisible = true">编辑资料</el-button>
          <el-button type="danger" plain @click="removePet">删除宠物</el-button>
        </div>
      </div>

      <div class="panels">
        <section class="panel">
          <div class="panel-head">
            <h2>健康档案</h2>
            <el-button type="primary" size="small" @click="openVaccine">＋ 添加记录</el-button>
          </div>

          <el-empty v-if="!pet.vaccines.length" description="还没有疫苗/驱虫记录" :image-size="80" />

          <el-timeline v-else>
            <el-timeline-item
              v-for="v in pet.vaccines"
              :key="v.id"
              :timestamp="v.doneDate || '未记录日期'"
              placement="top"
              :type="v.type === '疫苗' ? 'primary' : v.type === '驱虫' ? 'success' : 'info'"
            >
              <div class="record">
                <div class="record-title">
                  <strong>{{ v.name }}</strong>
                  <el-tag size="small" effect="plain">{{ v.type }}</el-tag>
                </div>
                <div class="record-meta">
                  <span v-if="v.nextDate">下次：{{ v.nextDate }}</span>
                  <span v-if="v.hospital">{{ v.hospital }}</span>
                  <span v-if="v.remark">{{ v.remark }}</span>
                </div>
                <el-button link type="danger" size="small" @click="removeVaccine(v)">删除</el-button>
              </div>
            </el-timeline-item>
          </el-timeline>
        </section>

        <section class="panel">
          <div class="panel-head">
            <h2>提醒</h2>
            <router-link to="/reminders" class="more">全部提醒 →</router-link>
          </div>

          <el-empty v-if="!reminders.length" description="暂无提醒" :image-size="80" />

          <ul v-else class="reminder-list">
            <li v-for="r in reminders.slice(0, 5)" :key="r.id" :class="{ unread: r.status === 0 }">
              <div class="reminder-title">{{ r.title }}</div>
              <div class="reminder-content">{{ r.content }}</div>
              <div class="reminder-date">{{ r.remindDate }}</div>
            </li>
          </ul>
        </section>
      </div>
    </template>

    <PetFormDialog v-model="editVisible" :pet="pet" @saved="load" />

    <el-dialog v-model="vaccineVisible" title="添加健康记录" width="520px" destroy-on-close>
      <el-form :model="vaccineForm" label-width="86px">
        <el-form-item label="类型">
          <el-select v-model="vaccineForm.type" style="width: 100%">
            <el-option label="疫苗" value="疫苗" />
            <el-option label="驱虫" value="驱虫" />
            <el-option label="体检" value="体检" />
          </el-select>
        </el-form-item>
        <el-form-item label="项目名称" required>
          <el-input v-model="vaccineForm.name" placeholder="猫三联 / 狂犬 / 体内驱虫" />
        </el-form-item>
        <el-form-item label="完成日期">
          <el-date-picker v-model="vaccineForm.doneDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="下次到期">
          <el-date-picker v-model="vaccineForm.nextDate" type="date" value-format="YYYY-MM-DD" style="width: 100%" />
        </el-form-item>
        <el-form-item label="医院">
          <el-input v-model="vaccineForm.hospital" placeholder="选填" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="vaccineForm.remark" type="textarea" :rows="2" placeholder="选填" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="vaccineVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitVaccine">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
.detail-page {
  max-width: 1080px;
  margin: 0 auto;
  padding: 28px 24px 64px;
}
.back {
  margin-bottom: 16px;
}
.loading {
  padding: 60px 0;
  text-align: center;
  color: #9aa7b4;
}
.profile {
  display: flex;
  align-items: center;
  gap: 20px;
  background: #fff;
  border-radius: 18px;
  padding: 24px;
  box-shadow: 0 4px 24px rgba(0, 60, 120, 0.08);

  .avatar {
    width: 88px;
    height: 88px;
    border-radius: 50%;
    object-fit: cover;
    background: #eef6ff;
  }
  .avatar--text {
    display: flex;
    align-items: center;
    justify-content: center;
    font-size: 34px;
    color: #0066cc;
    font-weight: 600;
  }
  h1 {
    font-size: 22px;
    color: #1b2b3a;
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 6px;
  }
  p {
    color: #7f8c9b;
    font-size: 14px;
  }
  .remark {
    margin-top: 4px;
    color: #9aa7b4;
    font-size: 13px;
  }
  .profile-actions {
    margin-left: auto;
    display: flex;
    gap: 8px;
  }
}
.panels {
  display: grid;
  grid-template-columns: 1.4fr 1fr;
  gap: 20px;
  margin-top: 20px;

  @media (max-width: 900px) {
    grid-template-columns: 1fr;
  }
}
.panel {
  background: #fff;
  border-radius: 18px;
  padding: 20px 24px;
  box-shadow: 0 4px 24px rgba(0, 60, 120, 0.08);
}
.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;

  h2 {
    font-size: 17px;
    color: #1b2b3a;
  }
  .more {
    font-size: 13px;
    color: #0066cc;
  }
}
.record-title {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #1b2b3a;
}
.record-meta {
  margin: 6px 0;
  display: flex;
  gap: 12px;
  flex-wrap: wrap;
  font-size: 13px;
  color: #7f8c9b;
}
.reminder-list {
  list-style: none;
  padding: 0;
  margin: 0;

  li {
    padding: 12px 0;
    border-bottom: 1px solid #f0f4f8;

    &:last-child {
      border-bottom: none;
    }

    &.unread .reminder-title::before {
      content: '';
      display: inline-block;
      width: 6px;
      height: 6px;
      border-radius: 50%;
      background: #f56c6c;
      margin-right: 6px;
      vertical-align: middle;
    }
  }
}
.reminder-title {
  font-size: 14px;
  color: #1b2b3a;
}
.reminder-content {
  margin-top: 4px;
  font-size: 13px;
  color: #7f8c9b;
  line-height: 1.5;
}
.reminder-date {
  margin-top: 4px;
  font-size: 12px;
  color: #b0bcc8;
}
</style>
