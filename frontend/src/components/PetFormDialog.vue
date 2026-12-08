<script setup lang="ts">
import { ref, watch, computed } from 'vue'
import { ElMessage } from 'element-plus'
import { uploadImage } from '@/api/upload'
import { createPet, updatePet } from '@/api/pet'
import type { PetDetail, PetForm } from '@/api/pet'

const props = defineProps<{ modelValue: boolean; pet?: PetDetail | null }>()
const emit = defineEmits<{
  (e: 'update:modelValue', v: boolean): void
  (e: 'saved'): void
}>()

const visible = computed({
  get: () => props.modelValue,
  set: (v: boolean) => emit('update:modelValue', v),
})

const emptyForm = (): PetForm => ({
  name: '', species: '猫', breed: '', gender: 0,
  birthday: '', weight: null, sterilized: 0, avatar: '', remark: '',
})

const form = ref<PetForm>(emptyForm())
const saving = ref(false)
const uploading = ref(false)

watch(
  () => props.modelValue,
  (open) => {
    if (!open) return
    if (props.pet && props.pet.id) {
      const p = props.pet
      form.value = {
        id: p.id, name: p.name, species: p.species, breed: p.breed || '',
        gender: p.gender ?? 0, birthday: p.birthday || '', weight: p.weight ?? null,
        sterilized: p.sterilized ?? 0, avatar: p.avatar || '', remark: p.remark || '',
      }
    } else {
      form.value = emptyForm()
    }
  }
)

async function handleUpload(option: any) {
  uploading.value = true
  try {
    const res = await uploadImage(option.file as File, 'avatar')
    form.value.avatar = res.url
    ElMessage.success('头像上传成功')
  } catch {
    ElMessage.error('上传失败，请重试')
  } finally {
    uploading.value = false
  }
}

async function submit() {
  if (!form.value.name.trim()) {
    ElMessage.warning('请填写宠物名字')
    return
  }
  saving.value = true
  try {
    if (form.value.id) {
      await updatePet(form.value.id, form.value)
      ElMessage.success('已保存')
    } else {
      await createPet(form.value)
      ElMessage.success('添加成功')
    }
    visible.value = false
    emit('saved')
  } catch (e: any) {
    ElMessage.error(e?.message || '保存失败')
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <el-dialog v-model="visible" :title="form.id ? '编辑宠物' : '添加宠物'" width="560px" destroy-on-close>
    <el-form :model="form" label-width="86px">
      <el-form-item label="头像">
        <el-upload :show-file-list="false" :http-request="handleUpload" accept="image/*">
          <img v-if="form.avatar" :src="form.avatar" class="avatar-preview" alt="avatar" />
          <div v-else class="avatar-upload">
            <span v-if="uploading">上传中…</span>
            <span v-else>＋ 上传</span>
          </div>
        </el-upload>
      </el-form-item>

      <el-form-item label="名字" required>
        <el-input v-model="form.name" maxlength="16" placeholder="例如：奶盖" />
      </el-form-item>

      <el-row :gutter="12">
        <el-col :span="12">
          <el-form-item label="种类">
            <el-select v-model="form.species" style="width: 100%">
              <el-option label="猫" value="猫" />
              <el-option label="犬" value="犬" />
              <el-option label="其他" value="其他" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="品种">
            <el-input v-model="form.breed" maxlength="16" placeholder="布偶 / 柯基" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="12">
        <el-col :span="12">
          <el-form-item label="性别">
            <el-select v-model="form.gender" style="width: 100%">
              <el-option label="未知" :value="0" />
              <el-option label="公" :value="1" />
              <el-option label="母" :value="2" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="生日">
            <el-date-picker
              v-model="form.birthday"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 100%"
            />
          </el-form-item>
        </el-col>
      </el-row>

      <el-row :gutter="12">
        <el-col :span="12">
          <el-form-item label="体重(kg)">
            <el-input-number v-model="form.weight" :min="0" :max="120" :step="0.1" :precision="1" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="已绝育">
            <el-switch v-model="form.sterilized" :active-value="1" :inactive-value="0" />
          </el-form-item>
        </el-col>
      </el-row>

      <el-form-item label="备注">
        <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="120" show-word-limit placeholder="过敏史、口味偏好等" />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="submit">保存</el-button>
    </template>
  </el-dialog>
</template>

<style scoped lang="scss">
.avatar-preview {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  object-fit: cover;
  display: block;
}
.avatar-upload {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  border: 1px dashed #c8d6e5;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  color: #7f8c9b;
  background: #f7fafd;
  cursor: pointer;
}
</style>
