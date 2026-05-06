package com.guang.documentmaker.service;

import com.guang.documentmaker.model.dto.article.ArticleQueryRequest;
import com.guang.documentmaker.model.dto.article.ArticleState;
import com.guang.documentmaker.model.enmus.ArticleStatusEnum;
import com.guang.documentmaker.model.entity.Article;
import com.guang.documentmaker.model.entity.User;
import com.guang.documentmaker.model.vo.ArticleVO;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.service.IService;

/**
 * @Author L.
 * @Date 2026/5/6 16:50
 * @Description TODO
 * @Version 1.0
 */
public interface ArticleService extends IService<Article> {
    String createArticleTask(String topic, User loginUser);

    Article getByTaskId(String taskId);

    void updateArticleStatus(String taskId, ArticleStatusEnum status, String errorMessage);

    void saveArticleContent(String taskId, ArticleState state);

    Page<ArticleVO> listArticleByPage(ArticleQueryRequest request, User loginUser);

    ArticleVO getArticleDetail(String taskId, User loginUser);

    boolean deleteArticle(Long id, User loginUser);
}
