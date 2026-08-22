package com.grasswatch.backend.repository;

import com.grasswatch.backend.domain.Inquiry;
import com.grasswatch.backend.domain.InquiryMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface InquiryMessageRepository extends JpaRepository<InquiryMessage, Long> {
    List<InquiryMessage> findAllByInquiryOrderByCreatedAtAscIdAsc(Inquiry inquiry);

    List<InquiryMessage> findByInquiryOrderByCreatedAtDescIdDesc(Inquiry inquiry, Pageable pageable);

    List<InquiryMessage> findByInquiryAndIdLessThanOrderByCreatedAtDescIdDesc(
            Inquiry inquiry,
            Long beforeId,
            Pageable pageable);

    List<InquiryMessage> findByInquiryAndIdGreaterThanOrderByCreatedAtAscIdAsc(
            Inquiry inquiry,
            Long afterId,
            Pageable pageable);
}
