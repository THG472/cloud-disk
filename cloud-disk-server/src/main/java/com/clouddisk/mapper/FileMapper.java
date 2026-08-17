package com.clouddisk.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.clouddisk.entity.FileEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface FileMapper extends BaseMapper<FileEntity> {

    @Update("UPDATE disk_file SET is_shared = 1, shared_by = #{sharedBy} WHERE id = #{id} AND deleted = 0")
    int shareFile(@Param("id") Long id, @Param("sharedBy") Long sharedBy);

    @Update("UPDATE disk_file SET is_shared = 0, shared_by = NULL WHERE id = #{id} AND deleted = 0")
    int unshareFile(@Param("id") Long id);
}
