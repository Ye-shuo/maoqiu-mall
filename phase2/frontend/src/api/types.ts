// ============================================================
// API 通用类型定义
// ============================================================

/** 后端统一响应格式 */
export interface ApiResponse<T = unknown> {
  code: number
  msg: string
  data: T
}

/** 分页请求参数 */
export interface PageParams {
  page?: number
  pageSize?: number
}

/** 分页响应数据 */
export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  pageSize: number
}

/** 商品筛选参数 */
export interface ProductQuery extends PageParams {
  keyword?: string
  categoryId?: number
  brandId?: number
  status?: number
  petType?: string
  lifeStage?: string
}

/** 订单筛选参数 */
export interface OrderQuery extends PageParams {
  keyword?: string
  status?: number
  startDate?: string
  endDate?: string
}

/** 用户筛选参数 */
export interface UserQuery extends PageParams {
  keyword?: string
  status?: number
}
