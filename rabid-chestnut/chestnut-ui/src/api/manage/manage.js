import request from '@/utils/request'

// 查询文章汇总管理列表
export function listManage(query) {
  return request({
    url: '/manage/manage/list',
    method: 'get',
    params: query
  })
}

// 查询文章汇总管理详细
export function getManage(id) {
  return request({
    url: '/manage/manage/' + id,
    method: 'get'
  })
}

// 新增文章汇总管理
export function addManage(data) {
  return request({
    url: '/manage/manage',
    method: 'post',
    data: data
  })
}

// 修改文章汇总管理
export function updateManage(data) {
  return request({
    url: '/manage/manage',
    method: 'put',
    data: data
  })
}

// 删除文章汇总管理
export function delManage(id) {
  return request({
    url: '/manage/manage/' + id,
    method: 'delete'
  })
}

// 批量发布文章
export function batchPublish(ids) {
  return request({
    url: '/manage/manage/batchPublish',
    method: 'post',
    data: ids
  })
}

// 批量退回文章
export function batchReject(ids) {
  return request({
    url: '/manage/manage/batchReject',
    method: 'post',
    data: ids
  })
}
// 批量下线文章
export function batchOffline(ids) {
  return request({
    url: '/manage/manage/batchOffline',
    method: 'post',
    data: ids
  })
}

// 批量设为待发布
export function batchToPublish(ids) {
  return request({
    url: '/manage/manage/batchToPublish',
    method: 'post',
    data: ids
  })
}

// 同步内容数据
export function syncContent() {
  return request({
    url: '/manage/manage/sync',
    method: 'post'
  })
}

// 更新栏目名称
export function updateCategories() {
  return request({
    url: '/manage/manage/updateCategories',
    method: 'post'
  })
}



export function getCatalogList() {
  return request({
    url: '/manage/manage/catalogTree',
    method: 'get'
  })
}

// 获取栏目树形结构
export function getCatalogTree() {
  return request({
    url: '/manage/manage/catalogTree',
    method: 'get'
  })
}

// 生成shtml文件
export function generateShtml(id) {
  return request({
    url: '/manage/manage/generateShtml/' + id,
    method: 'post'
  })
}

// 生成Elasticsearch索引
export function generateIndex(id) {
  return request({
    url: '/manage/manage/generateIndex/' + id,
    method: 'post'
  })
}

// 查看文章生成状态
export function getGenerateStatus(id) {
  return request({
    url: '/manage/manage/status/' + id,
    method: 'get'
  })
}
