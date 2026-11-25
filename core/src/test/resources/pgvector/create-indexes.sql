CREATE INDEX idx_posts_embedding ON posts USING hnsw (embedding vector_cosine_ops);
CREATE INDEX idx_post_comments_embedding ON post_comments USING hnsw (embedding vector_cosine_ops);
