package com.ojjudge.api.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.List;

/**
 * 覆盖保存题目用例的请求体。
 *
 * @author jacobzp
 */
public class ProblemCasesSaveRequest {

    @NotEmpty
    @Size(min = 1, max = 50)
    @Valid
    private List<ProblemCaseSaveItem> cases;

    public List<ProblemCaseSaveItem> getCases() {
        return cases;
    }

    public void setCases(List<ProblemCaseSaveItem> cases) {
        this.cases = cases;
    }
}
