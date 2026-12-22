package cn.vintage.region.mapper;

import cn.vintage.region.mapper.po.RegionPo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;


@Repository
public interface RegionPoMapper extends JpaRepository<RegionPo, Long> {
    Page<RegionPo> findByPid(Long pid, Pageable pageable);
}
