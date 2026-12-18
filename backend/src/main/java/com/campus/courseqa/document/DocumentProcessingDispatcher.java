package com.campus.courseqa.document;

import com.campus.courseqa.config.AppProperties;
import com.campus.courseqa.config.AsyncConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.task.TaskExecutor;
import org.springframework.core.task.TaskRejectedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Decides WHEN document processing starts:
 * <ul>
 *   <li>async mode (default): after the upload transaction has committed — a background thread
 *       must not read a row that is not yet visible in the database — via the bounded
 *       documentTaskExecutor pool;</li>
 *   <li>sync mode (tests / troubleshooting): immediately in the request thread.</li>
 * </ul>
 */
@Component
public class DocumentProcessingDispatcher {

    private static final Logger log = LoggerFactory.getLogger(DocumentProcessingDispatcher.class);

    private final DocumentProcessingService processingService;
    private final AppProperties properties;
    private final TaskExecutor documentTaskExecutor;

    public DocumentProcessingDispatcher(DocumentProcessingService processingService, AppProperties properties,
                                        @Qualifier(AsyncConfig.DOCUMENT_TASK_EXECUTOR) TaskExecutor documentTaskExecutor) {
        this.processingService = processingService;
        this.properties = properties;
        this.documentTaskExecutor = documentTaskExecutor;
    }

    public void dispatchAfterCommit(Long documentId) {
        if (!properties.getProcessing().isAsync()) {
            processingService.process(documentId);
            return;
        }
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    submit(documentId);
                }
            });
        } else {
            submit(documentId);
        }
    }

    private void submit(Long documentId) {
        try {
            documentTaskExecutor.execute(() -> processingService.process(documentId));
        } catch (TaskRejectedException ex) {
            log.error("Document processing queue is full; document {} rejected", documentId, ex);
            processingService.markFailed(documentId, "The server is busy right now. Please click Reprocess in a moment");
        }
    }
}
