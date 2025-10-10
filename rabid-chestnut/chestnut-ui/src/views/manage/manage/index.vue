<template>
  <div class="app-container">
    <!-- 筛选区 -->
    <el-form :model="queryParams" ref="queryForm" size="small" :inline="true">
      <el-form-item label="文章标题" prop="title">
        <el-input v-model="queryParams.title" placeholder="请输入文章标题" clearable />
      </el-form-item>
      <el-form-item label="栏目/分类" prop="category">
        <el-input v-model="queryParams.category" placeholder="请输入栏目/分类" clearable />
      </el-form-item>
      <el-form-item label="状态" prop="status">
        <el-select v-model="queryParams.status" placeholder="请选择状态" clearable>
          <el-option label="全部" :value="null" />
          <el-option label="待发布" :value="0" />
          <el-option label="已发布" :value="1" />
          <el-option label="已退回" :value="2" />
          <el-option label="已下线" :value="3" />
          <el-option label="已删除" :value="-1" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" icon="el-icon-search" size="small" @click="handleQuery">搜索</el-button>
        <el-button icon="el-icon-refresh" size="small" @click="resetQuery">重置</el-button>
      </el-form-item>
    </el-form>

    <!-- 表格上方批量操作按钮区 -->
    <div class="table-ops" style="margin-bottom: 10px;">
      <el-button type="primary" size="small" :disabled="!hasValidSelectedRows" @click="handleBatchPublish">发布</el-button>
      <el-button type="info" size="small" :disabled="!hasValidSelectedRows" @click="handleBatchToPublish">待发布</el-button>
      <el-button type="warning" size="small" :disabled="!hasValidSelectedRows" @click="handleBatchReject">退回</el-button>
      <el-button type="danger" size="small" :disabled="!hasValidSelectedRows" @click="handleBatchOffline">下线</el-button>
      <el-button type="success" size="small" :disabled="!queryParams.status && queryParams.status !== 0" @click="handlePublishAllByStatus">一键发布当前状态所有</el-button>
      <el-button type="info" size="small" @click="handleSyncContent">同步内容数据</el-button>
      <el-button type="warning" size="small" @click="handleUpdateCategories">更新栏目名称</el-button>
    </div>

    <!-- 操作按钮区 -->
    <el-row :gutter="10" class="mb8">
      <el-col :span="1.5">
        <el-button
          type="primary"
          plain
          icon="el-icon-plus"
          size="mini"
          @click="handleAdd"
          v-hasPermi="['manage:manage:add']"
        >新增</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="success"
          plain
          icon="el-icon-edit"
          size="mini"
          :disabled="single"
          @click="handleUpdate"
          v-hasPermi="['manage:manage:edit']"
        >修改</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="danger"
          plain
          icon="el-icon-delete"
          size="mini"
          :disabled="multiple"
          @click="handleDelete"
          v-hasPermi="['manage:manage:remove']"
        >删除</el-button>
      </el-col>
      <el-col :span="1.5">
        <el-button
          type="warning"
          plain
          icon="el-icon-download"
          size="mini"
          @click="handleExport"
          v-hasPermi="['manage:manage:export']"
        >导出</el-button>
      </el-col>
      <right-toolbar :showSearch.sync="showSearch" @queryTable="getList"></right-toolbar>
    </el-row>

    <!-- 表格区 -->
    <el-table
      ref="multipleTable"
      v-loading="loading"
      :data="articleList"
      @selection-change="handleSelectionChange"
      style="margin-top: 10px;"
      @row-click="handleRowClick"
    >
      <el-table-column type="selection" width="55" align="center" />
      <el-table-column label="文章标题" align="left" prop="title" min-width="200" show-overflow-tooltip>
        <template slot-scope="scope">
          <span class="article-title">{{ scope.row.title }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" align="center" prop="status" width="100">
        <template slot-scope="scope">
          <el-tag v-if="scope.row.status === 0" type="info" size="small">待发布</el-tag>
          <el-tag v-else-if="scope.row.status === 1" type="success" size="small">已发布</el-tag>
          <el-tag v-else-if="scope.row.status === 2" type="danger" size="small">已退回</el-tag>
          <el-tag v-else-if="scope.row.status === 3" type="warning" size="small">已下线</el-tag>
          <el-tag v-else-if="scope.row.status === -1" type="danger" size="small">已删除</el-tag>
          <el-tag v-else size="small">{{ scope.row.status }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="栏目/分类" align="center" prop="category" width="150" show-overflow-tooltip>
        <template slot-scope="scope">
          <span v-if="scope.row.category" class="category-name">{{ scope.row.category }}</span>
          <span v-else class="category-empty">未分类</span>
        </template>
      </el-table-column>
      <el-table-column label="创建时间" align="center" prop="createTime" width="160">
        <template slot-scope="scope">
          <span>{{ parseTime(scope.row.createTime) }}</span>
        </template>
      </el-table-column>
      <!-- 生成shtml列 - 隐藏 -->
      <el-table-column v-if="false" label="生成shtml" align="center" width="120">
        <template slot-scope="scope">
          <el-switch
            v-model="scope.row.generateShtml"
            :disabled="scope.row.status === 1"
            @change="handleShtmlChange(scope.row)"
            active-text="是"
            inactive-text="否">
          </el-switch>
        </template>
      </el-table-column>
      <!-- 生成索引列 - 隐藏 -->
      <el-table-column v-if="false" label="生成索引" align="center" width="120">
        <template slot-scope="scope">
          <el-switch
            v-model="scope.row.generateIndex"
            :disabled="scope.row.status === 1"
            @change="handleIndexChange(scope.row)"
            active-text="是"
            inactive-text="否">
          </el-switch>
        </template>
      </el-table-column>
      <el-table-column label="生成状态" align="center" width="120">
        <template slot-scope="scope">
          <el-button 
            type="primary" 
            size="mini" 
            @click="handleViewStatus(scope.row)"
            icon="el-icon-view">
            查看状态
          </el-button>
        </template>
      </el-table-column>
      <el-table-column label="操作" align="center" width="280">
        <template slot-scope="scope">
          <el-button type="text" size="small" @click="handlePreview(scope.row)">预览</el-button>
          <el-button type="text" size="small" @click="handleToPublish(scope.row)">待发布</el-button>
          <el-button type="text" size="small" @click="handlePublish(scope.row)">发布</el-button>
          <el-button type="text" size="small" @click="handleReject(scope.row)">退回</el-button>
          <el-button type="text" size="small" @click="handleOffline(scope.row)">下线</el-button>
          <el-button type="text" size="small" @click="handleUpdate(scope.row)">修改</el-button>
          <el-button type="text" size="small" style="color: #f56c6c" @click="handleDelete(scope.row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>
    
    <pagination
      v-show="total>0"
      :total="Number(total)"
      :page.sync="queryParams.pageNum"
      :limit.sync="queryParams.pageSize"
      @pagination="getList"
      style="margin-top: 10px;"
    />
    <!-- 添加或修改文章汇总管理对话框 -->
    <el-dialog :title="title" :visible.sync="open" width="500px" append-to-body>
      <el-form ref="form" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="文章标题" prop="title">
          <el-input v-model="form.title" placeholder="请输入文章标题" />
        </el-form-item>
        <el-form-item label="文章内容">
          <editor v-model="form.content" :min-height="192"/>
        </el-form-item>
        <el-form-item label="栏目/分类" prop="catalogId">
          <el-cascader
            v-model="form.catalogId"
            :options="catalogTreeList"
            :props="cascaderProps"
            placeholder="请选择栏目"
            clearable
            check-strictly
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="生成shtml">
          <el-switch
            v-model="form.generateShtml"
            active-text="是"
            inactive-text="否">
          </el-switch>
        </el-form-item>
        <el-form-item label="生成索引">
          <el-switch
            v-model="form.generateIndex"
            active-text="是"
            inactive-text="否">
          </el-switch>
        </el-form-item>
      </el-form>
      <div slot="footer" class="dialog-footer">
        <el-button type="primary" @click="submitForm">确 定</el-button>
        <el-button @click="cancel">取 消</el-button>
      </div>
    </el-dialog>

    <!-- 生成状态查看对话框 -->
    <el-dialog title="生成状态查看" :visible.sync="statusDialogVisible" width="600px">
      <div v-if="statusData">
        <el-descriptions :column="2" border>
          <el-descriptions-item label="文章ID">{{ statusData.articleId }}</el-descriptions-item>
          <el-descriptions-item label="文章标题">{{ statusData.title }}</el-descriptions-item>
          <el-descriptions-item label="shtml生成状态">
            <el-tag :type="statusData.generateShtml ? 'success' : 'info'">
              {{ statusData.generateShtml ? '已启用' : '未启用' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="索引生成状态">
            <el-tag :type="statusData.generateIndex ? 'success' : 'info'">
              {{ statusData.generateIndex ? '已启用' : '未启用' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="shtml文件路径" v-if="statusData.shtmlPath">
            <span style="word-break: break-all;">{{ statusData.shtmlPath }}</span>
          </el-descriptions-item>
          <el-descriptions-item label="shtml文件存在" v-if="statusData.shtmlPath">
            <el-tag :type="statusData.shtmlExists ? 'success' : 'danger'">
              {{ statusData.shtmlExists ? '存在' : '不存在' }}
            </el-tag>
          </el-descriptions-item>
          <el-descriptions-item label="Elasticsearch索引" v-if="statusData.generateIndex">
            <el-tag :type="statusData.indexExists ? 'success' : 'danger'">
              {{ statusData.indexExists ? '已生成' : '未生成' }}
            </el-tag>
          </el-descriptions-item>
        </el-descriptions>
      </div>
      <div slot="footer" class="dialog-footer">
        <el-button @click="statusDialogVisible = false">关 闭</el-button>
      </div>
    </el-dialog>
  </div>
</template>

<script>
import * as manageApi from '@/api/manage/manage'

export default {
  name: "Manage",
  data() {
    return {
      // 遮罩层
      loading: true,
      // 选中数组
      ids: [],
      // 选中的行数据
      selectedRows: [],
      // 非单个禁用
      single: true,
      // 非多个禁用
      multiple: true,
      // 显示搜索条件
      showSearch: true,
      // 总条数
      total: 0, // 确保total为数字
      // 文章汇总管理表格数据
      articleList: [],
      // 弹出层标题
      title: "",
      // 是否显示弹出层
      open: false,
      // 查询参数
      queryParams: {
        pageNum: 1,
        pageSize: 10,
        title: null,
        content: null,
        status: null,
        category: null,
        createTime: null,
        updateTime: null
      },
      // 表单参数
      form: {},
      // 状态查看对话框
      statusDialogVisible: false,
      statusData: {},
      // 表单校验
      rules: {
        title: [
          { required: true, message: "文章标题不能为空", trigger: "blur" }
        ],
        status: [
          { required: true, message: "状态不能为空", trigger: "blur" }
        ]
      },
      catalogList: [],
      catalogTreeList: [], // 新增：用于层级下拉框的选项数据
      cascaderProps: { // 新增：层级下拉框的属性配置
        value: 'catalogId',
        label: 'name',
        children: 'children',
        expandTrigger: 'click',
        checkStrictly: true
      }
    };
  },
  computed: {
    // 检查是否有有效的选中行
    hasValidSelectedRows() {
      // 允许所有选中的行进行批量操作，包括已删除状态的文章
      const result = this.selectedRows && this.selectedRows.length > 0;
      console.log('hasValidSelectedRows:', result, 'selectedRows:', this.selectedRows);
      return result;
    }
  },
  created() {
    this.getList();
    this.getCatalogList();
  },
  methods: {
    /** 查询文章汇总管理列表 */
    getList() {
      this.loading = true;
      manageApi.listManage(this.queryParams).then(response => {
        this.articleList = response.data.rows || [];
        this.total = Number(response.data.total || 0);
        this.loading = false;
      });
    },
    // 取消按钮
    cancel() {
      this.open = false;
      this.reset();
    },
    // 表单重置
    reset() {
      this.form = {
        id: null,
        title: null,
        content: null,
        category: null,
        status: 0,
        catalogId: null, // 确保栏目ID重置为null
        generateShtml: false, // 默认不生成shtml
        generateIndex: false // 默认不生成索引
      };
      this.resetForm("form");
    },
    /** 搜索按钮操作 */
    handleQuery() {
      this.queryParams.pageNum = 1;
      this.getList();
    },
    /** 重置按钮操作 */
    resetQuery() {
      this.resetForm("queryForm");
      this.handleQuery();
    },
    // 多选框选中数据
    handleSelectionChange(selection) {
      this.selectedRows = selection;
      this.ids = selection.map(item => item.id);
      this.single = selection.length !== 1;
      this.multiple = !selection.length;
      console.log('选中行数:', selection.length, 'multiple:', this.multiple, 'catalogId:', this.catalogId);
      
      // 移除对已删除状态文章的警告提示，允许进行批量操作
    },
    /** 新增按钮操作 */
    handleAdd() {
      this.reset();
      this.open = true;
      this.title = "添加文章汇总管理";
    },
    /** 修改按钮操作 */
    handleUpdate(row) {
      this.reset();
      const id = row.id || this.ids[0];
      manageApi.getManage(id).then(response => {
        this.form = response.data;
        
        // 为级联选择器构建栏目路径数组（check-strictly模式下）
        if (this.form.catalogId) {
          this.form.catalogId = this.buildCatalogPath(this.form.catalogId);
        }
        
        this.open = true;
        this.title = "修改文章汇总管理";
      });
    },
    /** 提交按钮 */
    submitForm() {
      this.$refs["form"].validate(valid => {
        if (valid) {
          // 处理级联选择器返回的栏目ID
          if (Array.isArray(this.form.catalogId)) {
            // 如果是数组，取最后一个ID作为最终的栏目ID
            this.form.catalogId = this.form.catalogId[this.form.catalogId.length - 1];
          }
          // 如果已经是单个值，直接使用
          
          if (this.form.id != null) {
            manageApi.updateManage(this.form).then(response => {
              this.$modal.msgSuccess("修改成功");
              this.open = false;
              this.getList();
            });
          } else {
            manageApi.addManage(this.form).then(response => {
              this.$modal.msgSuccess("新增成功");
              this.open = false;
              this.getList();
            });
          }
        }
      });
    },
    /** 删除按钮操作 */
    handleDelete(row) {
      const ids = row.id || this.ids;
      this.$modal.confirm('是否确认删除文章汇总管理编号为"' + ids + '"的数据项？').then(function() {
        return manageApi.delManage(ids);
      }).then(() => {
        this.getList();
        this.$modal.msgSuccess("删除成功");
      }).catch(() => {});
    },
    /** 导出按钮操作 */
    handleExport() {
      this.download('manage/manage/export', {
        ...this.queryParams
      }, `manage_${new Date().getTime()}.xlsx`)
    },
    getStatusLabel(status) {
      switch (status) {
        case 0: return '待发布';
        case 1: return '已发布';
        case 2: return '已退回';
        case 3: return '已下线';
        default: return status;
      }
    },
    getTagType(status) {
      switch (status) {
        case 0: return 'info';
        case 1: return 'success';
        case 2: return 'danger';
        case 3: return 'warning';
        default: return '';
      }
    },
    handleStatusChange(row, newStatus) {
      if (row.status === newStatus) return;
      manageApi.updateManage({ ...row, status: newStatus }).then(() => {
        this.$message.success('状态修改成功');
        this.getList();
      }).catch(() => {
        this.$message.error('状态修改失败');
      });
    },
    handlePublish(row) {
      const ids = row.id ? [row.id] : this.ids;
      manageApi.batchPublish(ids).then(() => {
        this.$message.success('发布成功');
        this.getList();
      }).catch(() => {
        this.$message.error('发布失败');
      });
    },
    handleBatchPublish() {
      if (this.ids.length === 0) {
        this.$message.warning('请选择要发布的文章');
        return;
      }
      this.loading = true;
      manageApi.batchPublish(this.ids).then(() => {
        this.$message.success('发布成功');
        this.getList();
      }).finally(() => {
        this.loading = false;
      })
    },
    handleReject(row) {
      const ids = row.id ? [row.id] : this.ids;
      manageApi.batchReject(ids).then(() => {
        this.$message.success('退回成功');
        this.getList();
      }).catch(() => {
        this.$message.error('退回失败');
      });
    },
    handleBatchReject() {
      if (this.ids.length === 0) {
        this.$message.warning('请选择要退回的文章');
        return;
      }
      this.loading = true;
      manageApi.batchReject(this.ids).then(() => {
        this.$message.success('退回成功');
        this.getList();
      }).finally(() => {
        this.loading = false;
      })
    },
    handleOffline(row) {
      const ids = row.id ? [row.id] : this.ids;
      manageApi.batchOffline(ids).then(() => {
        this.$message.success('下线成功');
        this.getList();
      }).catch(() => {
        this.$message.error('下线失败');
      });
    },
    handleBatchOffline() {
      if (this.ids.length === 0) {
        this.$message.warning('请选择要下线的文章');
        return;
      }
      this.loading = true;
      manageApi.batchOffline(this.ids).then(() => {
        this.$message.success('下线成功');
        this.getList();
      }).finally(() => {
        this.loading = false;
      })
    },
    handleBatchToPublish() {
      if (this.ids.length === 0) {
        this.$message.warning('请选择要设为待发布的文章');
        return;
      }
      this.loading = true;
      manageApi.batchToPublish(this.ids).then(() => {
        this.$message.success('设为待发布成功');
        this.getList();
      }).finally(() => {
        this.loading = false;
      })
    },
    handlePublishAllByStatus() {
      if (this.queryParams.status === null || this.queryParams.status === undefined || this.queryParams.status === '') {
        this.$message.warning('请选择要发布的状态');
        return;
      }
      this.loading = true;
      // 拉取当前状态下所有文章id，确保status为数字
      manageApi.listManage({ ...this.queryParams, pageNum: 1, pageSize: 9999, status: Number(this.queryParams.status) }).then(response => {
        const ids = (response.data.rows || []).filter(item => Number(item.status) === Number(this.queryParams.status)).map(item => item.id);
        if (ids.length === 0) {
          this.$message.warning('当前状态下没有需要发布的文章');
          this.loading = false;
          return;
        }
        this.$confirm('确定要一键发布当前状态下的所有文章吗？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        }).then(() => {
          manageApi.batchPublish(ids).then(() => {
            this.$message.success('一键发布成功');
            this.getList();
          }).finally(() => {
            this.loading = false;
          })
        }).catch(() => {
          this.loading = false;
        })
      })
    },
    handleRowClick(row, column, event) {
      // 排除多选框和操作列点击
      if (column.type !== 'selection' && column.property !== 'operation') {
        this.$refs.multipleTable.toggleRowSelection(row);
      }
    },
    handlePreview(row) {
      console.log('预览 contentId:', row.contentId, row);
      if (!row.contentId) {
        this.$message.warning('该文章没有关联主表内容，无法预览！');
        return;
      }
      if (row.status === -1) {
        this.$message.warning('该文章在内容管理中已删除，预览可能无法显示完整内容！');
      }
      const url = `/admin/cms/preview?type=content&dataId=${row.contentId}`;
      window.open(url, '_blank');
    },
    handleToPublish(row) {
      const ids = row.id ? [row.id] : this.ids;
      manageApi.batchToPublish(ids).then(() => {
        this.$message.success('设为待发布成功');
        this.getList();
      }).catch(() => {
        this.$message.error('设为待发布失败');
      });
    },
    handlePublish(row) {
      const ids = row.id ? [row.id] : this.ids;
      manageApi.batchPublish(ids).then(() => {
        this.$message.success('发布成功');
        this.getList();
      }).catch(() => {
        this.$message.error('发布失败');
      });
    },
    handleReject(row) {
      const ids = row.id ? [row.id] : this.ids;
      manageApi.batchReject(ids).then(() => {
        this.$message.success('退回成功');
        this.getList();
      }).catch(() => {
        this.$message.error('退回失败');
      });
    },
    handleOffline(row) {
      const ids = row.id ? [row.id] : this.ids;
      manageApi.batchOffline(ids).then(() => {
        this.$message.success('下线成功');
        this.getList();
      }).catch(() => {
        this.$message.error('下线失败');
      });
    },

    getCatalogList() {
      manageApi.getCatalogList().then(res => {
        this.catalogTreeList = res.data || []; // 直接使用API返回的树形数据
        // 为了兼容性，保留原有的catalogList
        this.catalogList = this.flattenCatalogTree(this.catalogTreeList);
      });
    },
    handleSyncContent() {
      this.loading = true;
      manageApi.syncContent().then(() => {
        this.$message.success('同步内容数据成功');
        this.getList();
      }).catch(() => {
        this.$message.error('同步内容数据失败');
      }).finally(() => {
        this.loading = false;
      });
    },
    handleUpdateCategories() {
      this.loading = true;
      manageApi.updateCategories().then(() => {
        this.$message.success('栏目名称更新成功');
        this.getList();
      }).catch(() => {
        this.$message.error('栏目名称更新失败');
      }).finally(() => {
        this.loading = false;
      });
    },
    // 构建层级下拉框的选项数据
    buildCatalogTree(list) {
      const map = {};
      const tree = [];
      list.forEach(item => {
        map[item.catalogId] = item;
      });
      list.forEach(item => {
        if (item.parentId) {
          const parent = map[item.parentId];
          if (parent) {
            if (!parent.children) {
              parent.children = [];
            }
            parent.children.push(item);
          }
        } else {
          tree.push(item);
        }
      });
      return tree;
    },
    // 扁平化树形结构，用于兼容旧代码
    flattenCatalogTree(tree) {
      const flatList = [];
      const traverse = (nodes) => {
        nodes.forEach(node => {
          flatList.push(node);
          if (node.children && node.children.length > 0) {
            traverse(node.children);
          }
        });
      };
      traverse(tree);
      return flatList;
    },
    // 构建级联选择器所需的栏目路径数组
    buildCatalogPath(catalogId) {
      const path = [];
      let currentId = catalogId;
      
      // 在扁平化的栏目列表中查找并构建路径
      const findPath = (id) => {
        const node = this.catalogList.find(item => item.catalogId === id);
        if (node) {
          path.unshift(node.catalogId);
          if (node.parentId && node.parentId !== 0) {
            findPath(node.parentId);
          }
        }
      };
      
      findPath(currentId);
      return path;
    },
    // 处理shtml生成开关变化
    handleShtmlChange(row) {
      this.updateArticleSettings(row, 'generateShtml', row.generateShtml);
    },
    // 处理索引生成开关变化
    handleIndexChange(row) {
      this.updateArticleSettings(row, 'generateIndex', row.generateIndex);
    },
    // 查看生成状态
    handleViewStatus(row) {
      this.statusDialogVisible = true;
      this.statusData = {
        articleId: row.id,
        title: row.title,
        generateShtml: row.generateShtml,
        generateIndex: row.generateIndex,
        shtmlPath: '',
        shtmlExists: false,
        indexExists: false
      };
      
      // 获取详细状态信息
      manageApi.getGenerateStatus(row.id).then(response => {
        if (response.code === 200) {
          this.statusData = response.data;
        } else {
          this.$message.error('获取状态信息失败：' + response.msg);
        }
      }).catch(error => {
        this.$message.error('获取状态信息失败：' + error.message);
      });
    },
    // 更新文章设置
    updateArticleSettings(row, field, value) {
      const updateData = {
        id: row.id,
        [field]: value
      };
      
      manageApi.updateManage(updateData).then(() => {
        this.$message.success(`${field === 'generateShtml' ? 'shtml生成' : '索引生成'}设置已更新`);
        // 如果启用了生成功能，触发相应的生成逻辑
        if (value) {
          this.triggerGeneration(row, field);
        }
      }).catch(() => {
        this.$message.error('设置更新失败');
        // 恢复原状态
        row[field] = !value;
      });
    },
    // 触发生成逻辑
    triggerGeneration(row, type) {
      if (type === 'generateShtml') {
        this.generateShtmlFile(row);
      } else if (type === 'generateIndex') {
        this.generateElasticsearchIndex(row);
      }
    },
    // 生成shtml文件
    generateShtmlFile(row) {
      manageApi.generateShtml(row.id).then(() => {
        this.$message.success('shtml文件生成成功');
      }).catch(() => {
        this.$message.error('shtml文件生成失败');
      });
    },
    // 生成Elasticsearch索引
    generateElasticsearchIndex(row) {
      manageApi.generateIndex(row.id).then(() => {
        this.$message.success('Elasticsearch索引生成成功');
      }).catch(() => {
        this.$message.error('Elasticsearch索引生成失败');
      });
    }
  }
};
</script>

<style lang="scss" scoped>
.article-title {
  font-weight: 500;
  color: #303133;

  &:hover {
    color: #409eff;
    cursor: pointer;
  }
}

.category-name {
  color: #606266;
  font-size: 13px;
}

.category-empty {
  color: #c0c4cc;
  font-size: 13px;
  font-style: italic;
}

.table-ops {
  .el-button {
    margin-right: 10px;

    &:last-child {
      margin-right: 0;
    }
  }
}

</style>
