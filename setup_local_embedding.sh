#!/bin/bash

# 本地 Embedding 模型部署脚本

echo "=========================================="
echo "本地 Embedding 模型部署工具"
echo "=========================================="

# 检查 Python 环境
if ! command -v python3 &> /dev/null; then
    echo "错误: 未找到 Python3"
    exit 1
fi

echo "Python 版本: $(python3 --version)"

# 创建虚拟环境
echo ""
echo "1. 创建虚拟环境..."
python3 -m venv venv
source venv/bin/activate

# 安装依赖
echo ""
echo "2. 安装依赖..."
pip install --upgrade pip
pip install torch sentence-transformers optimum onnx onnxruntime flask

# 选择模型
echo ""
echo "3. 选择要下载的模型:"
echo "   1) bge-small-zh-v1.5 (推荐，512维，95MB)"
echo "   2) bge-base-zh-v1.5 (768维，400MB)"
echo "   3) bge-large-zh-v1.5 (1024维，1.3GB)"
echo "   4) m3e-base (768维，400MB)"

read -p "请选择 (1-4): " choice

case $choice in
    1)
        MODEL_NAME="BAAI/bge-small-zh-v1.5"
        MODEL_DIR="bge-small-zh"
        ;;
    2)
        MODEL_NAME="BAAI/bge-base-zh-v1.5"
        MODEL_DIR="bge-base-zh"
        ;;
    3)
        MODEL_NAME="BAAI/bge-large-zh-v1.5"
        MODEL_DIR="bge-large-zh"
        ;;
    4)
        MODEL_NAME="moka-ai/m3e-base"
        MODEL_DIR="m3e-base"
        ;;
    *)
        echo "无效选择"
        exit 1
        ;;
esac

echo ""
echo "4. 下载模型: $MODEL_NAME"
python3 << EOF
from sentence_transformers import SentenceTransformer
print("正在下载模型...")
model = SentenceTransformer('$MODEL_NAME')
print("模型下载完成")
EOF

# 转换为 ONNX
echo ""
echo "5. 转换为 ONNX 格式..."
mkdir -p src/main/resources/models/$MODEL_DIR

python3 << EOF
from optimum.onnxruntime import ORTModelForFeatureExtraction
from transformers import AutoTokenizer

print("正在转换模型...")
model = ORTModelForFeatureExtraction.from_pretrained(
    '$MODEL_NAME',
    export=True
)
tokenizer = AutoTokenizer.from_pretrained('$MODEL_NAME')

# 保存
model.save_pretrained('src/main/resources/models/$MODEL_DIR')
tokenizer.save_pretrained('src/main/resources/models/$MODEL_DIR')
print("模型转换完成")
EOF

echo ""
echo "=========================================="
echo "部署完成！"
echo "=========================================="
echo ""
echo "模型位置: src/main/resources/models/$MODEL_DIR"
echo ""
echo "配置 application.yml:"
echo "embedding:"
echo "  provider: onnx"
echo "  onnx:"
echo "    model-path: models/$MODEL_DIR/model.onnx"
echo "    tokenizer-path: models/$MODEL_DIR/tokenizer.json"
echo ""
echo "或者启动 Python 服务:"
echo "python embedding_service.py"
