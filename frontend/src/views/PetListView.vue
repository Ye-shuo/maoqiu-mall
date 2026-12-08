<script setup lang="ts">
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { usePetStore } from '@/stores/pet'
import PetFormDialog from '@/components/PetFormDialog.vue'
import type { PetDetail } from '@/api/pet'

const router = useRouter()
const store = usePetStore()
const dialogVisible = ref(false)
const editing = ref<PetDetail | null>(null)

onMounted(() => {
  store.loadPets()
  store.loadReminders()
})

function openCreate() {
  editing.value = null
  dialogVisible.value = true
}

function openEdit(p: PetDetail) {
  editing.value = p
  dialogVisible.value = true
}

function goDetail(p: PetDetail) {
  if (p.id) router.push('/pets/' + p.id)
}

async function onSaved() {
  await store.loadPets(true)
}

async function remove(p: PetDetail) {
  try {
    await ElMessageBox.confirm('删除后该宠物的疫苗记录和提醒也会一起删除，确定吗？', '删除宠物', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '再想想',
    })
    await store.remove(p.id as number)
    ElMessage.success('已删除')
  } catch {
    // 取消删除
  }
}

function ageText(p: PetDetail) {
  if (p.ageMonth == null) return '年龄未知'
  if (p.ageMonth < 12) return p.ageMonth + ' 个月'
  return Math.floor(p.ageMonth / 12) + ' 岁 ' + (p.ageMonth % 12) + ' 个月'
}

function nextText(p: PetDetail) {
  if (!p.nextDate) return '暂无待办'
  return p.nextType + ' · ' + p.nextDate + ' 到期'
}
</script>

<template>
  <div class="pet-page">
    <div class="page-head container">
      <div>
        <h1>我的宠物</h1>
        <p>建立档案后，商城会按品种和月龄推荐商品，并在疫苗到期前提醒你。</p>
      </div>
      <el-button type="primary" size="large" @click="openCreate">＋ 添加宠物</el-button>
    </div>

    <div class="container">
      <div v-if="store.loading" class="loading">档案加载中…</div>

      <el-empty v-else-if="!store.pets.length" description="还没有宠物档案，先添加一只吧">
        <el-button type="primary" @click="openCreate">添加第一只宠物</el-button>
      </el-empty>

      <div v-else class="pet-grid">
        <div v-for="p in store.pets" :key="p.id" class="pet-card" @click="goDetail(p)">
          <div class="card-band"></div>
          <div class="card-body">
            <img v-if="p.avatar" :src="p.avatar" class="pet-avatar" alt="" />
            <div v-else class="pet-avatar pet-avatar--text">{{ p.name.slice(0, 1) }}</div>

            <div class="pet-name">
              {{ p.name }}
              <el-tag size="small" effect="plain">{{ p.species }}</el-tag>
            </div>
            <div class="pet-meta">{{ p.breed || '品种未填写' }} · {{ ageText(p) }}</div>

            <div class="pet-stats">
              <span>{{ p.weight ? p.weight + ' kg' : '体重未知' }}</span>
              <span>{{ p.sterilized ? '已绝育' : '未绝育' }}</span>
              <span>{{ p.vaccineCount || 0 }} 条记录</span>
            </div>

            <div class="pet-next" :class="{ 'is-due': p.nextDate }">
              <i class="dot"></i>{{ nextText(p) }}
            </div>

            <div class="pet-actions">
              <el-button size="small" @click.stop="openEdit(p)">编辑</el-button>
              <el-button size="small" type="danger" plain @click.stop="remove(p)">删除</el-button>
              <el-button size="small" type="primary" plain @click.stop="goDetail(p)">健康档案</el-button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <PetFormDialog v-model="dialogVisible" :pet="editing" @saved="onSaved" />
  </div>
</template>

<style scoped lang="scss">
.pet-page {
  padding: 32px 0 64px;
}
.container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 24px;
}
.page-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 24px;

  h1 {
    font-size: 26px;
    color: #1b2b3a;
    margin-bottom: 6px;
  }
  p {
    color: #7f8c9b;
    font-size: 14px;
  }
}
.loading {
  padding: 60px 0;
  text-align: center;
  color: #9aa7b4;
}
.pet-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: 20px;
}
.pet-card {
  background: #fff;
  border-radius: 16px;
  overflow: hidden;
  box-shadow: 0 4px 24px rgba(0, 60, 120, 0.08);
  cursor: pointer;
  transition: transform 0.2s ease, box-shadow 0.2s ease;

  &:hover {
    transform: translateY(-4px);
    box-shadow: 0 12px 32px rgba(0, 60, 120, 0.14);
  }
}
.card-band {
  height: 64px;
  background: linear-gradient(120deg, #0066cc, #4aa8ff);
}
.card-body {
  padding: 0 20px 20px;
  position: relative;
}
.pet-avatar {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  object-fit: cover;
  border: 4px solid #fff;
  margin-top: -36px;
  background: #eef6ff;
}
.pet-avatar--text {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  color: #0066cc;
  font-weight: 600;
}
.pet-name {
  margin-top: 10px;
  font-size: 18px;
  font-weight: 600;
  color: #1b2b3a;
  display: flex;
  align-items: center;
  gap: 8px;
}
.pet-meta {
  margin-top: 4px;
  color: #7f8c9b;
  font-size: 13px;
}
.pet-stats {
  margin-top: 14px;
  display: flex;
  gap: 14px;
  font-size: 13px;
  color: #5a6b7b;
}
.pet-next {
  margin-top: 14px;
  padding: 8px 12px;
  border-radius: 10px;
  background: #f4f8fc;
  color: #7f8c9b;
  font-size: 13px;
  display: flex;
  align-items: center;
  gap: 8px;

  .dot {
    width: 6px;
    height: 6px;
    border-radius: 50%;
    background: #b8c4d0;
  }

  &.is-due {
    background: #fff7e8;
    color: #b7791f;
    .dot {
      background: #f0a020;
    }
  }
}
.pet-actions {
  margin-top: 16px;
  display: flex;
  gap: 8px;
}
</style>
