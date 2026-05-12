package com.guang.documentmaker.mapper;

import com.guang.documentmaker.model.entity.PaymentRecord;
import com.mybatisflex.core.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 支付记录 Mapper
 *
 * @author Ocean
 */
@Mapper
public interface PaymentRecordMapper extends BaseMapper<PaymentRecord> {
}
