package com.guang.documentmaker.service;

import com.guang.documentmaker.model.dto.article.ArticleQueryRequest;
import com.guang.documentmaker.model.dto.article.ArticleState;
import com.guang.documentmaker.model.enmus.ArticlePhaseEnum;
import com.guang.documentmaker.model.enmus.ArticleStatusEnum;
import com.guang.documentmaker.model.entity.Article;
import com.guang.documentmaker.model.entity.User;
import com.guang.documentmaker.model.vo.ArticleVO;
import com.mybatisflex.core.paginate.Page;
import com.mybatisflex.core.service.IService;

import java.util.List;

/**
 * @Author L.
 * @Date 2026/5/6 16:50
 * @Description TODO
 * @Version 1.0
 */
public interface ArticleService extends IService<Article> {
    String createArticleTask(String topic, String style, User loginUser);

    Article getByTaskId(String taskId);

    void updateArticleStatus(String taskId, ArticleStatusEnum status, String errorMessage);

    void saveArticleContent(String taskId, ArticleState state);

    Page<ArticleVO> listArticleByPage(ArticleQueryRequest request, User loginUser);

    ArticleVO getArticleDetail(String taskId, User loginUser);

    boolean deleteArticle(Long id, User loginUser);

    void confirmTitle(String taskId, String mainTitle, String subTitle, String userDescription, User loginUser);

    void confirmOutline(String taskId, List<ArticleState.OutlineSection> outline, User loginUser);

    void updatePhase(String taskId, ArticlePhaseEnum phase);

    void saveTitleOptions(String taskId, List<ArticleState.TitleOption> titleOptions);

    List<ArticleState.OutlineSection> aiModifyOutline(String taskId, String modifySuggestion, User loginUser);
}
