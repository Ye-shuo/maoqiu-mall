// ============================================================
// 商品 API（含图片、规格、卖点）
// ============================================================

import request from './request'
import type { ProductQuery, PageResult } from './types'

// 商品类型
export interface Product {
  id: number
  categoryId: number
  // 可选：老数据/演示数据可能不带这两个字段，展示时用 || '通用' 兜底
  petType?: string
  lifeStage?: string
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
  createdAt: string
}

// 商品图片类型
export interface ProductImage {
  id: number
  productId: number
  imageUrl: string
  sortOrder: number
  createdAt: string
}

// 商品规格类型
export interface ProductSpec {
  id: number
  productId: number
  specName: string
  specValue: string
  sortOrder: number
}

// 商品卖点类型
export interface ProductFeature {
  id: number
  productId: number
  feature: string
  sortOrder: number
}

// 商品详情类型（统一接口返回）
export interface ProductDetail extends Product {
  images: ProductImage[]
  specs: ProductSpec[]
  features: ProductFeature[]
  categoryName?: string
  brandName?: string
}

// 评价相关类型
export interface ReviewSummary {
  rating: number
  total: number
  goodRate: number
  mediumRate: number
  badRate: number
}

export interface Review {
  id: number
  userId: number
  nickname: string
  avatar?: string
  rating: number
  content: string
  images?: string[]
  isAnonymous: boolean
  createdAt: string
}

export interface ReviewResult {
  summary: ReviewSummary
  list: Review[]
  total: number
  page: number
  pageSize: number
}

// ── 商品 CRUD ──

/** 获取商品列表（支持筛选分页） */
export async function getProducts(query?: ProductQuery): Promise<PageResult<Product>> {
  return await request.get('/products', { params: query })
}

/** 获取商品详情 */
export async function getProduct(id: number): Promise<Product> {
  return await request.get(`/products/${id}`)
}

/** 获取商品详情（统一接口，包含图片、规格、卖点） */
export async function getProductDetail(id: number): Promise<ProductDetail> {
  return await request.get(`/products/${id}`)
}

/** 获取商品评价 */
export async function getProductReviews(productId: number, page = 1, pageSize = 10): Promise<ReviewResult> {
  return await request.get(`/products/${productId}/reviews`, { params: { page, pageSize } })
}

/** 新增商品 */
export async function addProduct(data: Omit<Product, 'id' | 'createdAt'>): Promise<Product> {
  return await request.post('/products', data)
}

/** 更新商品 */
export async function updateProduct(id: number, data: Partial<Product>): Promise<Product> {
  return await request.put(`/products/${id}`, data)
}

/** 删除商品 */
export async function deleteProduct(id: number): Promise<void> {
  return await request.delete(`/products/${id}`)
}

// ── 商品图片 ──

/** 获取商品图片列表 */
export async function getProductImages(productId: number): Promise<ProductImage[]> {
  return await request.get(`/products/${productId}/images`)
}

/** 设置商品图片（整体替换） */
export async function setProductImages(productId: number, images: { imageUrl: string; sortOrder: number }[]): Promise<void> {
  return await request.put(`/products/${productId}/images`, images)
}

// ── 商品规格 ──

/** 获取商品规格 */
export async function getProductSpecs(productId: number): Promise<ProductSpec[]> {
  return await request.get(`/products/${productId}/specs`)
}

/** 设置商品规格（整体替换） */
export async function setProductSpecs(productId: number, specs: { specName: string; specValue: string; sortOrder: number }[]): Promise<void> {
  return await request.put(`/products/${productId}/specs`, specs)
}

// ── 商品卖点 ──

/** 获取商品卖点 */
export async function getProductFeatures(productId: number): Promise<ProductFeature[]> {
  return await request.get(`/products/${productId}/features`)
}

/** 设置商品卖点（整体替换） */
export async function setProductFeatures(productId: number, features: { feature: string; sortOrder: number }[]): Promise<void> {
  return await request.put(`/products/${productId}/features`, features)
}
