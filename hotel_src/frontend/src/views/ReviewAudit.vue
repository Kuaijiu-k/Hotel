<template>
  <div class="review-audit-container">
    <el-card shadow="never">
      <template #header>
        <h2>评论审核管理</h2>
      </template>

      <!-- 待审核评论列表 -->
      <el-table :data="pendingReviews" v-loading="loading" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        
        <el-table-column label="用户" width="150">
          <template #default="{ row }">
            <div style="display: flex; align-items: center">
              <el-avatar :size="30" :src="row.userAvatar" style="margin-right: 10px" />
              <span>{{ row.userName }}</span>
            </div>
          </template>
        </el-table-column>

        <el-table-column prop="propertyName" label="房源" width="200" />

        <el-table-column label="评分" width="180">
          <template #default="{ row }">
            <el-rate
              :model-value="row.overallRating / 2"
              disabled
              show-score
              :score-template="row.overallRating + ' 分'"
            />
          </template>
        </el-table-column>

        <el-table-column prop="comment" label="评论内容" show-overflow-tooltip />

        <el-table-column prop="createdAt" label="创建时间" width="180">
          <template #default="{ row }">
            {{ formatDate(row.createdAt) }}
          </template>
        </el-table-column>

        <el-table-column label="操作" width="200" fixed="right">
          <template #default="{ row }">
            <el-button type="success" size="small" @click="handleApprove(row)">
              通过
            </el-button>
            <el-button type="danger" size="small" @click="handleReject(row)">
              拒绝
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div class="pagination-container">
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

    <!-- 拒绝原因对话框 -->
    <el-dialog v-model="rejectDialogVisible" title="拒绝评论" width="500px">
      <el-form :model="rejectForm">
        <el-form-item label="拒绝原因" required>
          <el-input
            v-model="rejectForm.reason"
            type="textarea"
            :rows="4"
            placeholder="请输入拒绝原因（必填）..."
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmReject">确定</el-button>
      </template>
    </el-dialog>

    <!-- 通过审核对话框 -->
    <el-dialog v-model="approveDialogVisible" title="通过评论" width="500px">
      <el-form :model="approveForm">
        <el-form-item label="审核备注" required>
          <el-input
            v-model="approveForm.remark"
            type="textarea"
            :rows="4"
            placeholder="请输入审核备注（必填）..."
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="approveDialogVisible = false">取消</el-button>
        <el-button type="success" @click="confirmApprove">确认通过</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getPendingReviews, auditReviewByAdmin } from '@/api/review'

const loading = ref(false)
const pendingReviews = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)

const rejectDialogVisible = ref(false)
const rejectForm = ref({
  reviewId: null,
  reason: ''
})

const approveDialogVisible = ref(false)
const approveForm = ref({
  reviewId: null,
  remark: ''
})

// 格式化日期
const formatDate = (dateStr) => {
  if (!dateStr) return '-'
  return new Date(dateStr).toLocaleString('zh-CN')
}

// 加载待审核评论
const loadPendingReviews = async () => {
  try {
    loading.value = true
    const res = await getPendingReviews({
      page: currentPage.value,
      pageSize: pageSize.value
    })
    if (res.code === 200) {
      pendingReviews.value = res.data.records || []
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
  loadPendingReviews()
}

const handleSizeChange = (size) => {
  pageSize.value = size
  currentPage.value = 1
  loadPendingReviews()
}

// 通过审核 - 打开对话框
const handleApprove = (row) => {
  approveForm.value.reviewId = row.id
  approveForm.value.remark = 'AI审核通过，人工复审确认'
  approveDialogVisible.value = true
}

// 确认通过
const confirmApprove = async () => {
  if (!approveForm.value.remark.trim()) {
    ElMessage.warning('请输入审核备注')
    return
  }

  try {
    const res = await auditReviewByAdmin(
      approveForm.value.reviewId,
      1, // 1-通过
      approveForm.value.remark
    )
    if (res.code === 200) {
      ElMessage.success('审核通过')
      approveDialogVisible.value = false
      loadPendingReviews()
    } else {
      ElMessage.error(res.message || '操作失败')
    }
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

// 拒绝审核
const handleReject = (row) => {
  rejectForm.value.reviewId = row.id
  rejectForm.value.reason = ''
  rejectDialogVisible.value = true
}

// 确认拒绝
const confirmReject = async () => {
  if (!rejectForm.value.reason.trim()) {
    ElMessage.warning('请输入拒绝原因')
    return
  }

  try {
    const res = await auditReviewByAdmin(
      rejectForm.value.reviewId,
      0, // 0-拒绝
      rejectForm.value.reason
    )
    if (res.code === 200) {
      ElMessage.success('已拒绝该评论')
      rejectDialogVisible.value = false
      loadPendingReviews()
    } else {
      ElMessage.error(res.message || '操作失败')
    }
  } catch (error) {
    ElMessage.error('操作失败')
  }
}

onMounted(() => {
  loadPendingReviews()
})
</script>

<style scoped>
.review-audit-container {
  padding: 20px;
}

.review-audit-container h2 {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
}

.pagination-container {
  margin-top: 20px;
  display: flex;
  justify-content: center;
}
</style>
