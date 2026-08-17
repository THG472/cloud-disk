package com.clouddisk.dto;

import lombok.Data;
import java.util.ArrayList;
import java.util.List;

@Data
public class FolderTreeNode {
    private Long id;
    private String label;
    private List<FolderTreeNode> children;

    public FolderTreeNode() {
        this.children = new ArrayList<>();
    }

    public FolderTreeNode(Long id, String label) {
        this.id = id;
        this.label = label;
        this.children = new ArrayList<>();
    }
}
