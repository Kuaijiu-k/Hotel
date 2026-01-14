<template>
  <div class="my-reviews-container">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <h2>我的评论</h2>
          <div class="header-actions" v-if="selectedIds.length > 0">
            <el-button type="danger" @click="handleBatchDelete">
              批量删除 ({{ selectedIds.length }})
            </el-button>
          </div>
        </div>
      </template>

      <!-- 评论列表 -->
      <el-table
        ref="tableRef"
        :data="reviews"
        v-loading="loading"
        @selection-change="handleSelectionChange"
        stripe
      >
        <el-table-column type="selection" width="55" />

        <el-table-column label="房源" min-width="180">
          <template #default="{ row }">
            <div class="property-info">
              <span class="property-name">{{ row.propertyName || '未知房源' }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column label="评分" width="180">
          <template #default="{ row }">
            <el-rate
              :model-value="(row.overallRating || row.rating || 0) / 2"
              disabled
              show-score
              :score-template="(row.overallRating || row.rating || 0) + ' 分'"
            />
          </template>
        </el-table-column>

        <el-table-column label="评论内容" min-width="250">
          <template #default="{ row }">
            <div class="comment-content">
              {{ row.comment || row.content || '暂无评论内容' }}
            </div>
          </template>
        </el-table-column>

        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="getStatusType(row.status)" size="small">
              {{ getStatusText(row.status) }}
            </el-tag>
          </template>
        </el-table-column>

        <el-table-column label="房东回复" min-width="200">
          <template #default="{ row }">
            <div v-if="row.replyContent" class="reply-content">
              <el-tag type="info" size="small" style="margin-right: 5px;">房东</el-tag>
              {{ row.replyContent }}
            </div>
            <span v-else class="no-reply">暂无回复</span>
          </template>
        </el-table-column>

        <el-table-column label="评论时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.createdAt) }}
          </template>
        </el-table-column>

        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link size="small" @click="handleEdit(row)">
              编辑
            </el-button>
            <el-button type="danger" link size="small" @click="handleDelete(row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 空状态 -->
      <el-empty v-if="!loading && reviews.length === 0" description="暂无评论" />

      <!-- 分页 -->
      <div class="pagination-container" v-if="total > 0">
        <el-pagination
          :current-page="currentPage"
          :page-size="pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          @current-change="handlePageChange"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <!-- 编辑评论对话框 -->
    <el-dialog v-model="editDialogVisible" title="编辑评论" width="650px">
      <el-form :model="editForm" label-width="80px">
        <el-form-item label="房源">
          <el-input :value="editForm.propertyName" disabled />
        </el-form-item>
        <el-form-item label="评分">
          <el-rate
            :model-value="(editForm.overallRating || 0) / 2"
            disabled
            show-score
            :score-template="(editForm.overallRating || 0) + ' 分'"
          />
        </el-form-item>
        <el-form-item label="评论内容">
          <el-input
            v-model="editForm.comment"
            type="textarea"
            :rows="5"
            placeholder="请输入评论内容..."
            maxlength="500"
            show-word-limit
          />
        </el-form-item>
        <el-form-item label="评论图片" v-if="editForm.images && editForm.images.length > 0">
          <div class="edit-images-container">
            <div v-for="(img, idx) in editForm.images" :key="idx" class="edit-image-item">
              <el-image
                :src="img"
                fit="cover"
                class="edit-review-img"
                :preview-src-list="editForm.images"
              />
              <el-button
                type="danger"
                :icon="Delete"
                circle
                size="small"
                class="delete-img-btn"
                @click="handleRemoveImage(idx)"
              />
            </div>
          </div>
        </el-form-item>
        <el-form-item label="添加图片">
          <el-upload
            v-model:file-list="newImageList"
            action="#"
            list-type="picture-card"
            :auto-upload="false"
            :limit="6 - (editForm.images?.length || 0)"
            :on-preview="handlePreview"
            :before-upload="beforeUpload"
          >
            <el-icon><Plus /></el-icon>
          </el-upload>
          <div class="upload-hint">最多{{ 6 - (editForm.images?.length || 0) }}张，每张不超过5MB</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmEdit" :loading="saving">保存</el-button>
      </template>
    </el-dialog>

    <!-- 图片预览对话框 -->
    <el-dialog v-model="previewVisible" title="图片预览" width="600px">
      <el-image :src="previewImageUrl" fit="contain" style="width: 100%" />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Delete, Plus } from '@element-plus/icons-vue'
import { getMyReviews, updateReviewByUser, batchDeleteReviews } from '@/api/review'
import { uploadImage } from '@/api/upload'

const loading = ref(false)
const saving = ref(false)
const reviews = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const selectedIds = ref([])
const tableRef = ref(null)

// 编辑对话框
const editDialogVisible = ref(false)
const editForm = ref({
  id: null,
  propertyName: '',
  overallRating: 0,
  comment: '',
  images: []
})

// 图片相关
const newImageList = ref([])
const previewVisible = ref(false)
const previewImageUrl = ref('')

// 获取状态类型
const getStatusType = (status) => {
  const types = { 0: 'warning', 1: 'success', 2: 'info', 3: 'danger' }
  return types[status] || 'info'
}

// 获取状态文本
const getStatusText = (status) => {
  const texts = { 0: '待审核', 1: '已发布', 2: '已隐藏', 3: '已删除' }
  return texts[status] || '未知'
}

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString('zh-CN')
}

// 加载评论列表
const loadReviews = async () => {
  try {
    loading.value = true
    const res = await getMyReviews({
      page: currentPage.value,
      pageSize: pageSize.value
    })
    if (res.code === 200) {
      reviews.value = res.data.records || []
      total.value = res.data.total || 0
    }
  } catch (error) {
    ElMessage.error('加载评论列表失败')
  } finally {
    loading.value = false
  }
}

// 分页变化
const handlePageChange = (page) => {
  currentPage.value = page
  loadReviews()
}

const handleSizeChange = (size) => {
  pageSize.value = size
  currentPage.value = 1
  loadReviews()
}

// 选择变化
const handleSelectionChange = (selection) => {
  selectedIds.value = selection.map(item => item.id)
}

// 编辑评论
const handleEdit = (row) => {
  // 解析图片
  let images = []
  if (row.images) {
    try {
      images = typeof row.images === 'string' ? JSON.parse(row.images) : row.images
    } catch (e) {
      images = []
    }
  }
  
  editForm.value = {
    id: row.id,
    propertyName: row.propertyName || '未知房源',
    overallRating: row.overallRating || row.rating || 0,
    comment: row.comment || row.content || '',
    images: images
  }
  newImageList.value = []
  editDialogVisible.value = true
}

// 确认编辑
const confirmEdit = async () => {
  if (!editForm.value.comment.trim()) {
    ElMessage.warning('评论内容不能为空')
    return
  }

  try {
    saving.value = true
    
    // 上传新图片
    const uploadedImages = [...editForm.value.images]
    for (const item of newImageList.value) {
      if (item.raw) {
        try {
          const uploadRes = await uploadImage(item.raw)
          if (uploadRes.code === 200 && uploadRes.data && uploadRes.data.url) {
            uploadedImages.push(uploadRes.data.url)
          }
        } catch (err) {
          console.error('图片上传失败:', err)
        }
      }
    }
    
    // 将图片数组转为JSON字符串
    const imagesJson = uploadedImages.length > 0 ? JSON.stringify(uploadedImages) : null
    
    // 提交修改（包含评论内容和图片）
    const res = await updateReviewByUser(editForm.value.id, editForm.value.comment, imagesJson)
    if (res.code === 200) {
      ElMessage.success(res.data || '修改成功')
      editDialogVisible.value = false
      loadReviews()
    } else {
      ElMessage.error(res.message || '修改失败')
    }
  } catch (error) {
    ElMessage.error(error.response?.data?.message || '修改失败')
  } finally {
    saving.value = false
  }
}

// 删除已有图片
const handleRemoveImage = (idx) => {
  editForm.value.images.splice(idx, 1)
}

// 图片预览
const handlePreview = (file) => {
  previewImageUrl.value = file.url || URL.createObjectURL(file.raw)
  previewVisible.value = true
}

// 上传前验证
const beforeUpload = (file) => {
  const isImage = file.type.startsWith('image/')
  const isLt5M = file.size / 1024 / 1024 < 5

  if (!isImage) {
    ElMessage.error('只能上传图片文件!')
    return false
  }
  if (!isLt5M) {
    ElMessage.error('图片大小不能超过5MB!')
    return false
  }
  return false // 阻止自动上传
}

// 删除单个评论
const handleDelete = async (row) => {
  try {
    await ElMessageBox.confirm('确定要删除这条评论吗？删除后将不再显示。', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })

    const res = await batchDeleteReviews([row.id])
    if (res.code === 200) {
      ElMessage.success('删除成功')
      loadReviews()
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

// 批量删除
const handleBatchDelete = async () => {
  if (selectedIds.value.length === 0) {
    ElMessage.warning('请选择要删除的评论')
    return
  }

  try {
    await ElMessageBox.confirm(
      `确定要删除选中的 ${selectedIds.value.length} 条评论吗？删除后将不再显示。`,
      '批量删除确认',
      {
        confirmButtonText: '确定删除',
        cancelButtonText: '取消',
        type: 'warning'
      }
    )

    const res = await batchDeleteReviews(selectedIds.value)
    if (res.code === 200) {
      ElMessage.success(res.data || '删除成功')
      selectedIds.value = []
      if (tableRef.value) {
        tableRef.value.clearSelection()
      }
      loadReviews()
    } else {
      ElMessage.error(res.message || '删除失败')
    }
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败')
    }
  }
}

onMounted(() => {
  loadReviews()
})
</script>

<style scoped>
.my-reviews-container {
  padding: 20px;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.card-header h2 {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.property-info {
  display: flex;
  flex-direction: column;
}

.property-name {
  font-weight: 500;
  color: #303133;
}

.comment-content {
  max-width: 300px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  color: #606266;
  line-height: 1.5;
}

.reply-content {
  max-width: 200px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  color: #909399;
  font-size: 13px;
  line-height: 1.5;
}

.no-reply {
  color: #c0c4cc;
  font-size: 13px;
}

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: center;
}

/* 编辑图片样式 */
.edit-images-container {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.edit-image-item {
  position: relative;
  width: 100px;
  height: 100px;
}

.edit-review-img {
  width: 100px;
  height: 100px;
  border-radius: 8px;
  object-fit: cover;
}

.delete-img-btn {
  position: absolute;
  top: -8px;
  right: -8px;
  z-index: 1;
}

.upload-hint {
  margin-top: 8px;
  font-size: 12px;
  color: #909399;
}

:deep(.el-upload--picture-card) {
  width: 100px;
  height: 100px;
}

:deep(.el-upload-list--picture-card .el-upload-list__item) {
  width: 100px;
  height: 100px;
}
</style>
