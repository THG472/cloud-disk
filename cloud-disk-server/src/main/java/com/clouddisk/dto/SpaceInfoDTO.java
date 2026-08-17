package com.clouddisk.dto;

import lombok.Data;

@Data
public class SpaceInfoDTO {
    private Long spaceLimit;
    private Long usedSpace;
    private Long availableSpace;
}
