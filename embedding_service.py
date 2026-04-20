"""
Python Embedding 服务

支持多种模型：
- BAAI/bge-small-zh-v1.5 (中文，512维)
- BAAI/bge-base-zh-v1.5 (中文，768维)
- BAAI/bge-large-zh-v1.5 (中文，1024维)
- sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2 (多语言)

安装依赖：
pip install flask sentence-transformers torch

启动服务：
python embedding_service.py

测试：
curl -X POST http://localhost:5000/embed \
  -H "Content-Type: application/json" \
  -d '{"texts": ["你好世界", "Hello World"]}'
"""

from flask import Flask, request, jsonify
from sentence_transformers import SentenceTransformer
import logging
import time

# 配置日志
logging.basicConfig(level=logging.INFO)
logger = logging.getLogger(__name__)

app = Flask(__name__)

# 加载模型（可以根据需要切换）
MODEL_NAME = 'BAAI/bge-small-zh-v1.5'
logger.info(f"加载模型: {MODEL_NAME}")
model = SentenceTransformer(MODEL_NAME)
logger.info("模型加载完成")


@app.route('/health', methods=['GET'])
def health():
    """健康检查"""
    return jsonify({
        'status': 'healthy',
        'model': MODEL_NAME,
        'dimension': model.get_sentence_embedding_dimension()
    })


@app.route('/embed', methods=['POST'])
def embed():
    """生成 Embedding"""
    try:
        start_time = time.time()

        # 获取请求数据
        data = request.json
        texts = data.get('texts', [])

        if not texts:
            return jsonify({'error': '缺少 texts 参数'}), 400

        if not isinstance(texts, list):
            texts = [texts]

        logger.info(f"处理 {len(texts)} 个文本")

        # 生成 Embedding
        embeddings = model.encode(texts, normalize_embeddings=True)

        # 转换为列表
        embeddings_list = embeddings.tolist()

        elapsed = time.time() - start_time
        logger.info(f"生成完成，耗时: {elapsed:.3f}s")

        return jsonify({
            'embeddings': embeddings_list,
            'count': len(embeddings_list),
            'dimension': len(embeddings_list[0]),
            'elapsed_ms': int(elapsed * 1000)
        })

    except Exception as e:
        logger.error(f"生成 Embedding 失败: {str(e)}")
        return jsonify({'error': str(e)}), 500


@app.route('/models', methods=['GET'])
def list_models():
    """列出可用的模型"""
    models = [
        {
            'name': 'BAAI/bge-small-zh-v1.5',
            'dimension': 512,
            'language': 'Chinese',
            'size': '95MB'
        },
        {
            'name': 'BAAI/bge-base-zh-v1.5',
            'dimension': 768,
            'language': 'Chinese',
            'size': '400MB'
        },
        {
            'name': 'BAAI/bge-large-zh-v1.5',
            'dimension': 1024,
            'language': 'Chinese',
            'size': '1.3GB'
        },
        {
            'name': 'sentence-transformers/paraphrase-multilingual-MiniLM-L12-v2',
            'dimension': 384,
            'language': 'Multilingual',
            'size': '420MB'
        }
    ]
    return jsonify({
        'current_model': MODEL_NAME,
        'available_models': models
    })


if __name__ == '__main__':
    # 启动服务
    app.run(
        host='0.0.0.0',
        port=5000,
        debug=False,
        threaded=True
    )
