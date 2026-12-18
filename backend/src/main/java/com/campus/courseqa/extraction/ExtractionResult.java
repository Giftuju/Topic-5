package com.campus.courseqa.extraction;

import java.util.List;

/** The ordered blocks extracted from one document. */
public record ExtractionResult(List<ExtractedBlock> blocks) {

    public boolean isEmpty() {
        return blocks == null || blocks.isEmpty();
    }
}
