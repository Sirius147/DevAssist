package com.sirius.DevMate.domain.project;

import com.sirius.DevMate.domain.common.BaseTimeEntity;
import com.sirius.DevMate.domain.common.project.RequestMethod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter @NoArgsConstructor @AllArgsConstructor @Builder
public class Doc extends BaseTimeEntity {

    private Long docId;

    private Project project;

    private String name;

    private RequestMethod method;

    private String path;

    private String responseExample;

    private String parameter;

    public void changeName(String name) {
        this.name = name;
    }
    public void changePath(String path) {
        this.path = path;
    }
    public void changeMethod(RequestMethod method) {
        this.method = method;
    }
    public void changeResponseExample(String responseExample) {
        this.responseExample = responseExample;
    }
    public void changeParameter(String parameter) {
        this.parameter = parameter;
    }

}
