<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useAdminStore } from '../stores/admin'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { Product } from '../../api/product'
import { uploadImage } from '../../api/upload'

const adminStore = useAdminStore()
const loading = ref(false)
const uploading = ref(false)
const saving = ref(false)

// ── 搜索与筛选 ──
const searchKeyword = ref('')
const filterCategory = ref<number | ''>('')
const filterBrand = ref<number | ''>('')
const filterStatus = ref<number | ''>('')
const filterPetType = ref('')
const filterLifeStage = ref('')
const currentPage = ref(1)
const pageSize = ref(10)

// 按需加载数据
async function loadProducts() {
  loading.value = true
  try {
    const params: any = {
      page: currentPage.value,
      pageSize: pageSize.value,
    }
    if (searchKeyword.value) {
      params.keyword = searchKeyword.value
    }
    if (filterCategory.value !== '') {
      params.categoryId = filterCategory.value
    }
    if (filterBrand.value !== '') {
      params.brandId = filterBrand.value
    }
    if (filterStatus.value !== '') {
      params.status = filterStatus.value
    }
    if (filterPetType.value) {
      params.petType = filterPetType.value
    }
    if (filterLifeStage.value) {
      params.lifeStage = filterLifeStage.value
    }
    await adminStore.loadProducts(params)
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  await Promise.all([
    loadProducts(),
    adminStore.loadCategories(),
    adminStore.loadBrands(),
  ])
})

const pagedProducts = computed(() => adminStore.products)
const total = computed(() => adminStore.productsTotal)

function getCategoryName(id: number) {
  return adminStore.categories.find((c) => c.id === id)?.name || '未知'
}

function getBrandName(id: number) {
  if (!id) return '-'
  return adminStore.brands.find((b) => b.id === id)?.name || '-'
}

// ── 弹窗表单 ──
const dialogVisible = ref(false)
const isEdit = ref(false)
const activeTab = ref('basic')

// 商品基本信息
interface ProductForm {
  id?: number
  categoryId: number
  petType: string
  lifeStage: string
  brandId: number
  name: string
  subtitle: string
  mainImage: string
  price: number
  originalPrice: number
  stock: number
  sales: number
  rating: number
  reviewCount: number
  description: string
  tag: string
  status: number
  sortOrder: number
}

const defaultForm: ProductForm = {
  categoryId: 1,
  petType: '通用',
  lifeStage: '全阶段',
  brandId: 0,
  name: '',
  subtitle: '',
  mainImage: '',
  price: 0,
  originalPrice: 0,
  stock: 0,
  sales: 0,
  rating: 5.0,
  reviewCount: 0,
  description: '',
  tag: '',
  status: 1,
  sortOrder: 0,
}

const form = ref<ProductForm>({ ...defaultForm })

// 商品图片（详情轮播图）
interface ImageItem {
  imageUrl: string
  sortOrder: number
}
const galleryImages = ref<ImageItem[]>([])

// 商品规格参数
interface SpecItem {
  specName: string
  specValue: string
  sortOrder: number
}
const specs = ref<SpecItem[]>([])

// 商品卖点
interface FeatureItem {
  feature: string
  sortOrder: number
}
const features = ref<FeatureItem[]>([])

// ── 打开弹窗 ──
function handleAdd() {
  isEdit.value = false
  form.value = { ...defaultForm }
  galleryImages.value = []
  specs.value = []
  features.value = []
  activeTab.value = 'basic'
  dialogVisible.value = true
}

async function handleEdit(row: Product) {
  isEdit.value = true
  form.value = { ...row, petType: row.petType || '通用', lifeStage: row.lifeStage || '全阶段' }
  activeTab.value = 'basic'
  loading.value = true

  try {
    // 并行加载商品图片、规格、卖点
    await Promise.all([
      adminStore.loadProductImages(row.id),
      adminStore.loadProductSpecs(row.id),
      adminStore.loadProductFeatures(row.id),
    ])

    // 加载商品图片
    const imgs = adminStore.getProductImages(row.id)
    galleryImages.value = imgs.length > 0
      ? imgs.map((img) => ({ imageUrl: img.imageUrl, sortOrder: img.sortOrder }))
      : [{ imageUrl: row.mainImage, sortOrder: 1 }]

    // 加载商品规格
    const sp = adminStore.getProductSpecs(row.id)
    specs.value = sp.map((s) => ({ specName: s.specName, specValue: s.specValue, sortOrder: s.sortOrder }))

    // 加载商品卖点
    const ft = adminStore.getProductFeatures(row.id)
    features.value = ft.map((f) => ({ feature: f.feature, sortOrder: f.sortOrder }))
  } catch (error) {
    console.error('加载商品详情失败:', error)
    ElMessage.error('加载商品详情失败')
  } finally {
    loading.value = false
  }

  dialogVisible.value = true
}

// ── 保存商品 ──
async function handleSave() {
  if (!form.value.name) {
    ElMessage.warning('请输入商品名称')
    activeTab.value = 'basic'
    return
  }
  if (!form.value.price || form.value.price <= 0) {
    ElMessage.warning('请输入有效的售价')
    activeTab.value = 'basic'
    return
  }

  saving.value = true
  try {
    if (isEdit.value && form.value.id) {
      await adminStore.updateProduct(form.value.id, form.value)
      // 保存图片、规格、卖点
      await Promise.all([
        adminStore.setProductImages(form.value.id, galleryImages.value),
        adminStore.setProductSpecs(form.value.id, specs.value),
        adminStore.setProductFeatures(form.value.id, features.value),
      ])
      ElMessage.success('更新成功')
    } else {
      const newProduct = await adminStore.addProduct(form.value as Omit<Product, 'id' | 'createdAt'>)
      if (newProduct) {
        await Promise.all([
          adminStore.setProductImages(newProduct.id, galleryImages.value),
          adminStore.setProductSpecs(newProduct.id, specs.value),
          adminStore.setProductFeatures(newProduct.id, features.value),
        ])
      }
      ElMessage.success('添加成功')
    }
    dialogVisible.value = false
    loadProducts()
  } catch (error: any) {
    ElMessage.error(error.message || '保存失败')
  } finally {
    saving.value = false
  }
}

// ── 搜索与分页 ──
function handleSearch() {
  currentPage.value = 1
  loadProducts()
}

function handlePageChange(page: number) {
  currentPage.value = page
  loadProducts()
}

function handleSizeChange(size: number) {
  pageSize.value = size
  currentPage.value = 1
  loadProducts()
}

// ── 删除 / 上下架 ──
async function handleDelete(row: Product) {
  try {
    await ElMessageBox.confirm(`确定要删除商品「${row.name}」吗？删除后关联的图片、规格、卖点也将被清除。`, '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning',
    })
    await adminStore.deleteProduct(row.id)
    ElMessage.success('已删除')
  } catch (error: any) {
    if (error !== 'cancel') {
      ElMessage.error(error.message || '删除失败')
    }
  }
}

async function handleToggleStatus(row: Product) {
  const newStatus = row.status === 1 ? 0 : 1
  try {
    await adminStore.updateProduct(row.id, { status: newStatus })
    ElMessage.success(newStatus === 1 ? '已上架' : '已下架')
  } catch (error: any) {
    ElMessage.error(error.message || '操作失败')
  }
}

function handleReset() {
  searchKeyword.value = ''
  filterCategory.value = ''
  filterBrand.value = ''
  filterStatus.value = ''
  filterPetType.value = ''
  filterLifeStage.value = ''
  currentPage.value = 1
  loadProducts()
}

// ── 主图上传 ──
async function handleMainImageUpload(file: { raw: File }) {
  uploading.value = true
  try {
    const result = await uploadImage(file.raw, 'product')
    form.value.mainImage = result.url
    ElMessage.success('主图上传成功')
  } catch (error: any) {
    ElMessage.error(error.message || '上传失败')
  } finally {
    uploading.value = false
  }
}

// ── 详情图管理 ──
async function handleGalleryUpload(file: { raw: File }) {
  uploading.value = true
  try {
    const result = await uploadImage(file.raw, 'product')
    galleryImages.value.push({
      imageUrl: result.url,
      sortOrder: galleryImages.value.length + 1,
    })
    ElMessage.success('详情图上传成功')
  } catch (error: any) {
    ElMessage.error(error.message || '上传失败')
  } finally {
    uploading.value = false
  }
}

function removeGalleryImage(index: number) {
  galleryImages.value.splice(index, 1)
  galleryImages.value.forEach((img, idx) => { img.sortOrder = idx + 1 })
}

// ── 规格参数管理 ──
function addSpec() {
  specs.value.push({ specName: '', specValue: '', sortOrder: specs.value.length + 1 })
}

function removeSpec(index: number) {
  specs.value.splice(index, 1)
  specs.value.forEach((s, idx) => { s.sortOrder = idx + 1 })
}

// ── 卖点管理 ──
function addFeature() {
  features.value.push({ feature: '', sortOrder: features.value.length + 1 })
}

function removeFeature(index: number) {
  features.value.splice(index, 1)
  features.value.forEach((f, idx) => { f.sortOrder = idx + 1 })
}
</script>

<template>
  <div class="product-manage">
    <!-- 搜索栏 -->
    <el-card shadow="never" class="search-card">
      <el-form :inline="true" @submit.prevent>
        <el-form-item label="商品名称">
          <el-input v-model="searchKeyword" placeholder="搜索商品名称" clearable style="width: 180px" />
        </el-form-item>
        <el-form-item label="分类">
          <el-select v-model="filterCategory" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="cat in adminStore.categories" :key="cat.id" :label="cat.name" :value="cat.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="品牌">
          <el-select v-model="filterBrand" placeholder="全部" clearable style="width: 130px">
            <el-option v-for="b in adminStore.brands" :key="b.id" :label="b.name" :value="b.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="filterStatus" placeholder="全部" clearable style="width: 100px">
            <el-option label="上架" :value="1" />
            <el-option label="下架" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="适用宠物">
          <el-select v-model="filterPetType" placeholder="全部" clearable style="width: 100px">
            <el-option label="通用" value="通用" />
            <el-option label="猫" value="猫" />
            <el-option label="犬" value="犬" />
          </el-select>
        </el-form-item>
        <el-form-item label="生命阶段">
          <el-select v-model="filterLifeStage" placeholder="全部" clearable style="width: 100px">
            <el-option label="全阶段" value="全阶段" />
            <el-option label="幼年" value="幼年" />
            <el-option label="成年" value="成年" />
            <el-option label="老年" value="老年" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 商品表格 -->
    <el-card shadow="never" class="table-card">
      <template #header>
        <div class="card-header">
          <span>商品列表</span>
          <el-button type="primary" @click="handleAdd">
            <i class="fa-solid fa-plus" style="margin-right: 6px"></i>添加商品
          </el-button>
        </div>
      </template>

      <el-table :data="pagedProducts" v-loading="loading" stripe border style="width: 100%">
        <el-table-column label="商品" min-width="230">
          <template #default="{ row }">
            <div class="product-cell">
              <img :src="row.mainImage" :alt="row.name" class="product-img" />
              <div class="product-info">
                <div class="product-name">{{ row.name }}</div>
                <div class="product-sub">{{ row.subtitle }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="分类" min-width="90">
          <template #default="{ row }">{{ getCategoryName(row.categoryId) }}</template>
        </el-table-column>
          <el-table-column label="适用" min-width="130">
            <template #default="{ row }">
              <el-tag size="small" effect="plain">{{ row.petType || '通用' }}</el-tag>
              <el-tag size="small" type="success" effect="plain" style="margin-left: 4px">{{ row.lifeStage || '全阶段' }}</el-tag>
            </template>
          </el-table-column>
        <el-table-column label="品牌" min-width="80">
          <template #default="{ row }">{{ getBrandName(row.brandId) }}</template>
        </el-table-column>
        <el-table-column label="价格" min-width="100">
          <template #default="{ row }">
            <span class="price">¥{{ row.price }}</span>
            <span v-if="row.originalPrice > row.price" class="original-price">¥{{ row.originalPrice }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="stock" label="库存" width="70" />
        <el-table-column prop="sales" label="销量" width="70" />
        <el-table-column label="标签" width="70">
          <template #default="{ row }">
            <el-tag v-if="row.tag" size="small" type="danger">{{ row.tag }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="70">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
              {{ row.status === 1 ? '上架' : '下架' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button text type="primary" size="small" @click="handleEdit(row)">编辑</el-button>
            <el-button text :type="row.status === 1 ? 'warning' : 'success'" size="small" @click="handleToggleStatus(row)">
              {{ row.status === 1 ? '下架' : '上架' }}
            </el-button>
            <el-button text type="danger" size="small" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @current-change="handlePageChange"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <!-- ── 商品编辑弹窗（多Tab） ── -->
    <el-dialog v-model="dialogVisible" :title="isEdit ? '编辑商品' : '添加商品'" width="780px" top="4vh">
      <el-tabs v-model="activeTab" class="product-tabs">
        <!-- Tab 1: 基本信息 -->
        <el-tab-pane label="基本信息" name="basic">
          <el-form :model="form" label-width="80px">
            <el-form-item label="商品名称" required>
              <el-input v-model="form.name" placeholder="请输入商品名称" maxlength="255" show-word-limit />
            </el-form-item>
            <el-form-item label="副标题">
              <el-input v-model="form.subtitle" placeholder="请输入副标题" maxlength="500" show-word-limit />
            </el-form-item>
            <el-row :gutter="16">
              <el-col :span="12">
                <el-form-item label="分类" required>
                  <el-select v-model="form.categoryId" style="width: 100%">
                    <el-option v-for="cat in adminStore.categories.filter(c => c.status === 1)" :key="cat.id" :label="cat.name" :value="cat.id" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="品牌">
                  <el-select v-model="form.brandId" clearable placeholder="选择品牌" style="width: 100%">
                    <el-option label="无品牌" :value="0" />
                    <el-option v-for="b in adminStore.brands.filter(b => b.status === 1)" :key="b.id" :label="b.name" :value="b.id" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="16">
              <el-col :span="12">
                <el-form-item label="适用宠物">
                  <el-select v-model="form.petType" style="width: 100%">
                    <el-option label="通用" value="通用" />
                    <el-option label="猫" value="猫" />
                    <el-option label="犬" value="犬" />
                  </el-select>
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="生命阶段">
                  <el-select v-model="form.lifeStage" style="width: 100%">
                    <el-option label="全阶段" value="全阶段" />
                    <el-option label="幼年" value="幼年" />
                    <el-option label="成年" value="成年" />
                    <el-option label="老年" value="老年" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="16">
              <el-col :span="12">
                <el-form-item label="售价" required>
                  <el-input-number v-model="form.price" :min="0" :precision="2" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="12">
                <el-form-item label="原价">
                  <el-input-number v-model="form.originalPrice" :min="0" :precision="2" style="width: 100%" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-row :gutter="16">
              <el-col :span="8">
                <el-form-item label="库存">
                  <el-input-number v-model="form.stock" :min="0" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="排序">
                  <el-input-number v-model="form.sortOrder" :min="0" style="width: 100%" />
                </el-form-item>
              </el-col>
              <el-col :span="8">
                <el-form-item label="标签">
                  <el-select v-model="form.tag" clearable placeholder="无" style="width: 100%">
                    <el-option label="爆款" value="爆款" />
                    <el-option label="新品" value="新品" />
                    <el-option label="热卖" value="热卖" />
                    <el-option label="限时" value="限时" />
                  </el-select>
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="商品描述">
              <el-input v-model="form.description" type="textarea" :rows="4" placeholder="请输入商品详情描述" maxlength="5000" show-word-limit />
            </el-form-item>
            <el-form-item label="状态">
              <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="上架" inactive-text="下架" />
            </el-form-item>
          </el-form>
        </el-tab-pane>

        <!-- Tab 2: 商品图片 -->
        <el-tab-pane label="商品图片" name="images">
          <div class="tab-section">
            <div class="section-title">商品主图</div>
            <div class="main-image-area">
              <div v-if="form.mainImage" class="main-image-preview">
                <img :src="form.mainImage" />
                <el-button class="remove-btn" type="danger" size="small" circle @click="form.mainImage = ''">
                  <i class="fa-solid fa-times"></i>
                </el-button>
              </div>
              <el-upload
                v-else
                :auto-upload="false"
                :show-file-list="false"
                accept="image/*"
                :disabled="uploading"
                @change="handleMainImageUpload"
              >
                <div class="upload-trigger">
                  <i v-if="uploading" class="fa-solid fa-spinner fa-spin"></i>
                  <i v-else class="fa-solid fa-cloud-arrow-up"></i>
                  <span>{{ uploading ? '上传中...' : '上传主图' }}</span>
                </div>
              </el-upload>
              <div class="upload-tip">建议尺寸 800x800，支持 JPG/PNG 格式</div>
            </div>

            <div class="section-title" style="margin-top: 24px">详情轮播图</div>
            <div class="gallery-area">
              <div v-for="(img, idx) in galleryImages" :key="idx" class="gallery-item">
                <img :src="img.imageUrl" />
                <el-button class="remove-btn" type="danger" size="small" circle @click="removeGalleryImage(idx)">
                  <i class="fa-solid fa-times"></i>
                </el-button>
                <div class="gallery-order">排序: {{ img.sortOrder }}</div>
              </div>
              <el-upload
                :auto-upload="false"
                :show-file-list="false"
                accept="image/*"
                :disabled="uploading"
                @change="handleGalleryUpload"
              >
                <div class="upload-trigger">
                  <i v-if="uploading" class="fa-solid fa-spinner fa-spin"></i>
                  <i v-else class="fa-solid fa-plus"></i>
                  <span>{{ uploading ? '上传中...' : '添加图片' }}</span>
                </div>
              </el-upload>
            </div>
          </div>
        </el-tab-pane>

        <!-- Tab 3: 规格参数 -->
        <el-tab-pane label="规格参数" name="specs">
          <div class="tab-section">
            <div class="section-header">
              <span class="section-title">商品规格参数</span>
              <el-button type="primary" size="small" @click="addSpec">
                <i class="fa-solid fa-plus" style="margin-right: 4px"></i>添加规格
              </el-button>
            </div>
            <div v-if="specs.length === 0" class="empty-tip">暂无规格参数，点击上方按钮添加</div>
            <div v-for="(spec, idx) in specs" :key="idx" class="spec-row">
              <el-input v-model="spec.specName" placeholder="规格名称，如：颜色" style="width: 200px" />
              <el-input v-model="spec.specValue" placeholder="规格值，如：黑色" style="flex: 1" />
              <el-button type="danger" text @click="removeSpec(idx)">
                <i class="fa-solid fa-trash"></i>
              </el-button>
            </div>
          </div>
        </el-tab-pane>

        <!-- Tab 4: 商品卖点 -->
        <el-tab-pane label="商品卖点" name="features">
          <div class="tab-section">
            <div class="section-header">
              <span class="section-title">卖点信息</span>
              <el-button type="primary" size="small" @click="addFeature">
                <i class="fa-solid fa-plus" style="margin-right: 4px"></i>添加卖点
              </el-button>
            </div>
            <div v-if="features.length === 0" class="empty-tip">暂无卖点信息，点击上方按钮添加</div>
            <div v-for="(feat, idx) in features" :key="idx" class="feature-row">
              <span class="feature-index">{{ idx + 1 }}</span>
              <el-input v-model="feat.feature" placeholder="请输入卖点描述，如：A18 Pro芯片，性能提升20%" style="flex: 1" />
              <el-button type="danger" text @click="removeFeature(idx)">
                <i class="fa-solid fa-trash"></i>
              </el-button>
            </div>
          </div>
        </el-tab-pane>
      </el-tabs>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSave">保存商品</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped lang="scss">
.product-manage {
  .search-card {
    margin-bottom: 16px;
  }

  .table-card {
    .card-header {
      display: flex;
      align-items: center;
      justify-content: space-between;
    }
  }

  .product-cell {
    display: flex;
    align-items: center;
    gap: 10px;

    .product-img {
      width: 50px;
      height: 50px;
      border-radius: 6px;
      object-fit: cover;
    }

    .product-info {
      .product-name {
        font-size: 13px;
        font-weight: 500;
        color: #333;
      }

      .product-sub {
        font-size: 12px;
        color: #999;
        margin-top: 2px;
      }
    }
  }

  .price {
    color: #f56c6c;
    font-weight: 600;
  }

  .original-price {
    color: #ccc;
    text-decoration: line-through;
    font-size: 12px;
    margin-left: 6px;
  }

  .pagination-wrap {
    display: flex;
    justify-content: flex-end;
    margin-top: 16px;
  }
}

// ── Tab 内容样式 ──
.product-tabs {
  :deep(.el-tabs__content) {
    padding: 8px 0;
    min-height: 380px;
    max-height: 55vh;
    overflow-y: auto;
  }
}

.tab-section {
  .section-title {
    font-size: 14px;
    font-weight: 600;
    color: #333;
    margin-bottom: 12px;
  }

  .section-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
    margin-bottom: 12px;
  }
}

// 主图上传
.main-image-area {
  .main-image-preview {
    position: relative;
    width: 150px;
    height: 150px;

    img {
      width: 100%;
      height: 100%;
      border-radius: 8px;
      object-fit: cover;
      border: 1px solid #eee;
    }

    .remove-btn {
      position: absolute;
      top: -8px;
      right: -8px;
    }
  }

  .upload-tip {
    font-size: 12px;
    color: #999;
    margin-top: 8px;
  }
}

.upload-trigger {
  width: 150px;
  height: 150px;
  border: 2px dashed #dcdfe6;
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  cursor: pointer;
  transition: border-color 0.2s;
  color: #999;

  i {
    font-size: 28px;
  }

  span {
    font-size: 13px;
  }

  &:hover {
    border-color: #409eff;
    color: #409eff;
  }
}

// 详情图
.gallery-area {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;

  .gallery-item {
    position: relative;
    width: 120px;
    height: 120px;

    img {
      width: 100%;
      height: 100%;
      border-radius: 8px;
      object-fit: cover;
      border: 1px solid #eee;
    }

    .remove-btn {
      position: absolute;
      top: -8px;
      right: -8px;
    }

    .gallery-order {
      position: absolute;
      bottom: 4px;
      left: 4px;
      background: rgba(0, 0, 0, 0.5);
      color: #fff;
      font-size: 11px;
      padding: 2px 6px;
      border-radius: 4px;
    }
  }

  .upload-trigger {
    width: 120px;
    height: 120px;
  }
}

// 规格参数
.spec-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 10px;
}

// 卖点
.feature-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 10px;

  .feature-index {
    width: 28px;
    height: 28px;
    border-radius: 50%;
    background: #409eff;
    color: #fff;
    font-size: 13px;
    font-weight: 600;
    display: flex;
    align-items: center;
    justify-content: center;
    flex-shrink: 0;
  }
}

.empty-tip {
  text-align: center;
  color: #999;
  padding: 40px 0;
  font-size: 14px;
}
</style>
