<script setup lang="ts">
import { onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { usePetStore } from '@/stores/pet'

const router = useRouter()
const store = usePetStore()

onMounted(() => {
  store.loadReminders()
})

async function markRead(id: number) {
  try {
    await store.markRead(id)
  } catch {
    ElMessage.error('操作失败')
  }
}

async function markAll() {
  try {
    await store.markAllRead()
    ElMessage.success('已全部标为已读')
  } catch {
    ElMessage.error('操作失败')
  }
}
</script>

<template>
  <div class="reminder-page container">
    <div class="head">
      <div>
        <h1>提醒中心</h1>
        <p>疫苗、驱虫到期前 7 天自动生成，未读 {{ store.unreadCount }} 条</p>
      </div>
      <el-button :disabled="!store.unreadCount" @click="markAll">全部标为已读</el-button>
    </div>

    <el-empty v-if="!store.reminders.length" description="暂无提醒，按时记录疫苗就会自动提醒你" />

    <ul v-else class="list">
      <li v-for="r in store.reminders" :key="r.id" :class="{ unread: r.status === 0 }">
        <div class="main">
          <div class="title">
            {{ r.title }}
            <el-tag size="small" effect="plain">{{ r.type }}</el-tag>
          </div>
          <div class="content">{{ r.content }}</div>
          <div class="date">提醒日期：{{ r.remindDate }}</div>
        </div>
        <div class="actions">
          <el-button v-if="r.petId" link type="primary" @click="router.push('/pets/' + r.petId)">查看宠物</el-button>
          <el-button v-if="r.status === 0" link @click="markRead(r.id)">标为已读</el-button>
          <span v-else class="read-flag">已读</span>
        </div>
      </li>
    </ul>
  </div>
</template>

<style scoped lang="scss">
.reminder-page {
  max-width: 900px;
  margin: 0 auto;
  padding: 32px 24px 64px;
}
.head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 20px;

  h1 {
    font-size: 24px;
    color: #1b2b3a;
    margin-bottom: 6px;
  }
  p {
    font-size: 14px;
    color: #7f8c9b;
  }
}
.list {
  list-style: none;
  padding: 0;
  margin: 0;

  li {
    display: flex;
    align-items: center;
    gap: 16px;
    background: #fff;
    border-radius: 14px;
    padding: 18px 20px;
    margin-bottom: 12px;
    box-shadow: 0 4px 20px rgba(0, 60, 120, 0.06);
    border-left: 3px solid transparent;

    &.unread {
      border-left-color: #f56c6c;
    }
  }
}
.title {
  font-size: 15px;
  font-weight: 600;
  color: #1b2b3a;
  display: flex;
  align-items: center;
  gap: 8px;
}
.content {
  margin-top: 6px;
  font-size: 13px;
  color: #7f8c9b;
}
.date {
  margin-top: 6px;
  font-size: 12px;
  color: #b0bcc8;
}
.actions {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 4px;
  white-space: nowrap;
}
.read-flag {
  font-size: 12px;
  color: #b0bcc8;
}
</style>
