import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Generates the demonstration course documents in samples/valid and the deliberately
 * broken files in samples/invalid. Run from the project root with the backend's classpath:
 *
 *   mvn -q -f backend/pom.xml dependency:build-classpath -Dmdep.outputFile=/tmp/courseqa-cp.txt
 *   java -cp "$(cat /tmp/courseqa-cp.txt)" samples/tools/GenerateSamples.java
 */
public class GenerateSamples {

    private static final Path VALID = Path.of("samples/valid");
    private static final Path INVALID = Path.of("samples/invalid");

    public static void main(String[] args) throws Exception {
        Files.createDirectories(VALID);
        Files.createDirectories(INVALID);

        generateDatabasePdf();
        generateSoftwareTestingDocx();
        generateOperatingSystemsTxt();
        generateDataStructuresMarkdown();
        generateInvalidSamples();

        System.out.println("Sample generation finished.");
    }

    // ------------------------------------------------------------------ PDF
    private static void generateDatabasePdf() throws IOException {
        PdfBuilder pdf = new PdfBuilder();
        pdf.heading("CS301 Database Systems - Lecture Notes");
        pdf.subheading("1. The Relational Model and Keys");
        pdf.paragraph("A relational database stores data in tables (relations) made of rows (tuples) and columns (attributes). Each row describes one entity and each column describes one property of that entity. A relation is a set of rows, so duplicate rows are not allowed.");
        pdf.paragraph("A primary key is a column or a combination of columns that uniquely identifies each row in a table. A primary key can never be NULL and every table should have exactly one primary key. A candidate key is any minimal set of columns that could serve as the primary key; the primary key is the chosen candidate key. A composite key is a key made of two or more columns, for example (student_id, course_id) in an enrolment table.");
        pdf.paragraph("A foreign key is a column in one table that references the primary key of another table. The foreign key enforces referential integrity: every non-NULL value in the foreign key column must exist in the referenced table. For example, the course_id column in the enrolments table references the id column of the courses table.");
        pdf.subheading("2. Database Normalization");
        pdf.paragraph("Database normalization is the process of organising the columns and tables of a relational database to reduce redundant data and prevent update, insertion and deletion anomalies. Normalization replaces large tables with smaller, well-structured relations linked by foreign keys. Each normal form adds a stricter rule on functional dependencies.");
        pdf.paragraph("First normal form (1NF) requires that every column contains only atomic (indivisible) values and that there are no repeating groups of columns. A table that stores several phone numbers in one column, or repeats columns phone1, phone2 and phone3, violates 1NF.");
        pdf.paragraph("Second normal form (2NF) requires that the table is in 1NF and that every non-key column depends on the whole primary key, not on part of it. A table with a composite key (student_id, course_id) that stores student_name violates 2NF because student_name depends only on student_id (a partial dependency).");
        pdf.paragraph("Third normal form (3NF) requires that the table is in 2NF and that no non-key column depends on another non-key column (no transitive dependency). For example, if an employee table stores department_id and department_name, then department_name depends on department_id rather than directly on the employee key, so department data should be moved to a separate departments table.");
        pdf.paragraph("Boyce-Codd normal form (BCNF) is a stronger version of 3NF: every determinant in the table must be a candidate key. BCNF removes rare anomalies that remain in 3NF when a table has multiple overlapping candidate keys.");
        pdf.pageBreak();
        pdf.subheading("3. Anomalies and Denormalization");
        pdf.paragraph("An update anomaly occurs when data that is stored in several places must be changed in every place; missing one copy leaves the database inconsistent. An insertion anomaly occurs when a new fact cannot be recorded because another unrelated fact is missing, for example being unable to add a new course until at least one student enrols in it. A deletion anomaly occurs when deleting one row accidentally destroys unrelated information.");
        pdf.paragraph("Denormalization is the deliberate introduction of redundancy, for example storing a calculated total or duplicating a course name, to speed up frequent read queries. It is used in reporting and data warehouse systems and trades write complexity and extra storage for faster reads.");
        pdf.subheading("4. Structured Query Language (SQL)");
        pdf.paragraph("Structured Query Language (SQL) is the standard language for relational databases. Data definition language (DDL) creates and changes structures with CREATE TABLE, ALTER TABLE and DROP TABLE. Data manipulation language (DML) works with rows using SELECT, INSERT, UPDATE and DELETE. Data control language (DCL) manages permissions with GRANT and REVOKE.");
        pdf.paragraph("An INNER JOIN returns only rows that have matching values in both tables. A LEFT JOIN returns every row of the left table plus matching rows of the right table, filling NULL for unmatched columns. Aggregated queries use COUNT, SUM, AVG, MIN and MAX together with GROUP BY; the HAVING clause filters groups after aggregation, whereas WHERE filters individual rows before grouping.");
        pdf.subheading("5. Indexes and Query Performance");
        pdf.paragraph("An index is an auxiliary data structure that lets the database find rows without scanning the whole table. Most relational indexes use a B+ tree, which keeps keys sorted and supports fast equality and range lookups in logarithmic time. A composite index covers several columns in a defined order; a query can use it efficiently only when it filters on a leftmost prefix of that order.");
        pdf.paragraph("A full table scan reads every row and becomes slow as tables grow. The EXPLAIN statement shows the execution plan of a query, including which indexes are used. Indexes speed up reads but must be updated on every INSERT, UPDATE and DELETE, so every extra index adds write cost.");
        pdf.pageBreak();
        pdf.subheading("6. Transactions and ACID Properties");
        pdf.paragraph("A transaction is a sequence of operations executed as one logical unit. A bank transfer that debits one account and credits another must either complete fully or have no effect at all. The four ACID properties describe correct transaction behaviour.");
        pdf.paragraph("Atomicity means all operations of a transaction succeed together or none of them is applied. Consistency means a transaction moves the database from one valid state to another valid state, preserving all constraints. Isolation means concurrent transactions do not interfere with each other and behave as if they ran one after another. Durability means that once a transaction is committed, its changes survive crashes and restarts.");
        pdf.paragraph("Isolation is controlled by isolation levels. READ UNCOMMITTED allows dirty reads of uncommitted data. READ COMMITTED prevents dirty reads but allows non-repeatable reads. REPEATABLE READ keeps rows stable inside a transaction and is the default level in MySQL InnoDB. SERIALIZABLE gives the strictest behaviour at the cost of less concurrency.");
        pdf.paragraph("Locking controls concurrent access to rows. A deadlock occurs when two transactions each hold a lock the other one needs, so neither can continue; the database detects the cycle and rolls one transaction back.");
        pdf.subheading("7. Practice Questions");
        pdf.paragraph("Question 1. Explain the difference between 2NF and 3NF using an example with a composite key.");
        pdf.paragraph("Question 2. Why can a foreign key be NULL while a primary key cannot?");
        pdf.paragraph("Question 3. Describe how an index improves query performance and why indexes slow down INSERT statements.");
        pdf.paragraph("Question 4. What is a deadlock and how do databases resolve it?");
        pdf.save(VALID.resolve("CS301_Lecture_Notes_Database_Systems.pdf"));
    }

    private static final class PdfBuilder {
        private final PDDocument document = new PDDocument();
        private final PDFont regular = new PDType1Font(Standard14Fonts.FontName.HELVETICA);
        private final PDFont bold = new PDType1Font(Standard14Fonts.FontName.HELVETICA_BOLD);
        private final float margin = 54f;
        private final float pageWidth = PDRectangle.A4.getWidth();
        private final float pageHeight = PDRectangle.A4.getHeight();
        private PDPageContentStream stream;
        private float y;

        PdfBuilder() throws IOException {
            newPage();
        }

        private void newPage() throws IOException {
            if (stream != null) {
                stream.close();
            }
            PDPage page = new PDPage(PDRectangle.A4);
            document.addPage(page);
            stream = new PDPageContentStream(document, page);
            y = pageHeight - margin;
        }

        private void ensureSpace(float needed) throws IOException {
            if (y - needed < margin) {
                newPage();
            }
        }

        void heading(String text) throws IOException {
            ensureSpace(30);
            y -= 16;
            stream.beginText();
            stream.setFont(bold, 16);
            stream.newLineAtOffset(margin, y);
            stream.showText(text);
            stream.endText();
            y -= 10;
        }

        void subheading(String text) throws IOException {
            ensureSpace(26);
            y -= 14;
            stream.beginText();
            stream.setFont(bold, 12);
            stream.newLineAtOffset(margin, y);
            stream.showText(text);
            stream.endText();
            y -= 6;
        }

        void paragraph(String text) throws IOException {
            float size = 10.5f;
            float leading = 14f;
            List<String> lines = wrap(text, regular, size, pageWidth - 2 * margin);
            for (String line : lines) {
                ensureSpace(leading);
                y -= leading;
                stream.beginText();
                stream.setFont(regular, size);
                stream.newLineAtOffset(margin, y);
                stream.showText(line);
                stream.endText();
            }
            y -= 4;
        }

        void pageBreak() throws IOException {
            newPage();
        }

        void save(Path path) throws IOException {
            stream.close();
            document.save(path.toFile());
            document.close();
        }

        private static List<String> wrap(String text, PDFont font, float size, float maxWidth) throws IOException {
            List<String> lines = new ArrayList<>();
            StringBuilder line = new StringBuilder();
            for (String word : text.split(" ")) {
                String candidate = line.isEmpty() ? word : line + " " + word;
                if (font.getStringWidth(candidate) / 1000f * size > maxWidth && !line.isEmpty()) {
                    lines.add(line.toString());
                    line = new StringBuilder(word);
                } else {
                    line = new StringBuilder(candidate);
                }
            }
            if (!line.isEmpty()) {
                lines.add(line.toString());
            }
            return lines;
        }
    }

    // ------------------------------------------------------------------ DOCX
    private static void generateSoftwareTestingDocx() throws IOException {
        try (XWPFDocument doc = new XWPFDocument()) {
            addHeading(doc, "SE302 Software Engineering - Testing, Agile and Version Control", 18, "Heading1");
            addHeading(doc, "1. Software Testing Fundamentals", 14, "Heading2");
            addParagraph(doc, "Verification asks the question: are we building the product right? It checks that each development phase satisfies the specification through reviews, inspections and static analysis. Validation asks: are we building the right product? It checks that the finished software meets the real needs of the customer through system testing, acceptance testing and user trials. Together they are called verification and validation (V and V).");
            addParagraph(doc, "Testing is organised in levels. Unit testing checks a single function or class in isolation. Integration testing checks that modules work together and exchange data correctly. System testing checks the complete application against its requirements, including performance and security. Acceptance testing is performed with or for the customer to decide whether the software is fit for delivery.");
            addParagraph(doc, "Black-box testing designs tests from the specification without looking at the source code; techniques include equivalence partitioning, boundary value analysis and decision tables. White-box testing uses knowledge of the internal structure and measures coverage such as statement coverage, branch coverage and path coverage. A good test case states its preconditions, input data, steps and the expected result, and it is repeatable.");
            addHeading(doc, "2. Test-Driven Development and Regression Testing", 14, "Heading2");
            addParagraph(doc, "Test-driven development (TDD) is a cycle of three short steps: write a failing test for the next small requirement (red), write the simplest production code that makes the test pass (green), then improve the design without changing behaviour (refactor). TDD produces a safety net of automated tests and keeps the design focused on observable behaviour.");
            addParagraph(doc, "A regression bug is a defect introduced when new changes break functionality that used to work. Regression testing re-runs existing tests after every change to detect such defects early. Continuous integration (CI) automates building the project and running the whole test suite on every commit so that broken changes are found within minutes.");
            addHeading(doc, "3. Agile Delivery and Version Control", 14, "Heading2");
            addParagraph(doc, "Scrum is an agile framework built on short iterations called sprints, usually two weeks long. The product owner orders the product backlog, the Scrum master removes obstacles, and the development team delivers a potentially shippable increment every sprint. Daily stand-up meetings, sprint planning, the sprint review and the retrospective are the main events; the product backlog, sprint backlog and increment are the main artefacts.");
            addParagraph(doc, "A user story describes a small piece of user value in the form: as a role, I want a goal so that I receive a benefit. Acceptance criteria define the conditions that must be true for the story to be accepted, for example: a student cannot read another student's query history.");
            addParagraph(doc, "Git is a distributed version control system. Developers create a feature branch for each story, commit small logical changes with clear messages, push the branch and open a pull request so teammates can review the difference before merging. A merge conflict happens when two branches modify the same lines; the developer resolves it manually, commits the resolution and runs the tests again before merging.");
            addHeading(doc, "4. Estimation, Risk and Technical Debt", 14, "Heading2");
            addParagraph(doc, "Story points are relative estimates of effort, complexity and uncertainty. Velocity is the average number of story points a team completes per sprint and is used to forecast how much work fits into the next sprint. A risk register lists each risk with its probability, impact, owner and mitigation action.");
            addParagraph(doc, "Technical debt is the extra future cost caused by quick shortcuts, such as missing tests, duplicated code or unclear design. Like financial debt, it must be repaid deliberately through refactoring, otherwise every new change becomes slower and more error-prone.");

            XWPFTable table = doc.createTable(5, 3);
            String[][] rows = {
                    {"Testing level", "Main purpose", "Typical owner"},
                    {"Unit testing", "Verify one function or class in isolation", "Developer"},
                    {"Integration testing", "Verify that modules work together", "Developer"},
                    {"System testing", "Verify the complete system and its qualities", "QA engineer"},
                    {"Acceptance testing", "Decide whether the product is fit for delivery", "Customer"}
            };
            for (int r = 0; r < rows.length; r++) {
                XWPFTableRow row = table.getRow(r);
                for (int c = 0; c < 3; c++) {
                    XWPFTableCell cell = row.getCell(c);
                    XWPFParagraph p = cell.getParagraphs().get(0);
                    var run = p.createRun();
                    run.setText(rows[r][c]);
                    if (r == 0) {
                        run.setBold(true);
                    }
                }
            }
            try (var out = Files.newOutputStream(VALID.resolve("SE302_Software_Testing_and_Agile.docx"))) {
                doc.write(out);
            }
        }
    }

    private static void addHeading(XWPFDocument doc, String text, int size, String styleId) {
        XWPFParagraph p = doc.createParagraph();
        p.setStyle(styleId);
        var run = p.createRun();
        run.setText(text);
        run.setBold(true);
        run.setFontSize(size);
    }

    private static void addParagraph(XWPFDocument doc, String text) {
        XWPFParagraph p = doc.createParagraph();
        var run = p.createRun();
        run.setText(text);
        run.setFontSize(11);
    }

    // ------------------------------------------------------------------ TXT
    private static void generateOperatingSystemsTxt() throws IOException {
        String text = """
                CS305 Operating Systems - Process Scheduling (Lecture 6)

                A process is a program in execution with its own address space. A thread is the smallest unit of execution inside a process; threads of the same process share memory, open files and signals, while each thread has its own stack, program counter and register set. Switching the CPU from one process or thread to another is called a context switch and taking the context switch itself costs time because the operating system must save and restore state.

                The CPU scheduler selects which process in the ready queue runs next. Scheduling criteria include CPU utilisation, throughput (number of processes completed per unit time), turnaround time (completion time minus arrival time), waiting time (total time spent in the ready queue) and response time (time from submission to the first response). No single algorithm optimises every criterion; interactive systems favour low response time while batch systems favour high throughput.

                First Come First Served (FCFS) runs processes in arrival order. It is simple and non-preemptive, but a long process arriving first creates the convoy effect that delays every process behind it. Shortest Job First (SJF) selects the process with the smallest next CPU burst and is provably optimal for average waiting time, but the next burst length is unknown and must be estimated from past bursts using exponential averaging. Shortest Remaining Time First (SRTF) is the preemptive version of SJF: a newly arriving process preempts the running one when its remaining time is shorter.

                Round Robin (RR) scheduling gives every process a fixed time slice called the time quantum, usually 10 to 100 milliseconds. When the quantum expires the process is preempted and placed at the back of the ready queue. RR provides good response time and fairness, and performance depends heavily on the quantum: a very large quantum degenerates into FCFS, while a very small quantum causes excessive context switch overhead.

                Priority scheduling runs the process with the highest priority first, with priorities set internally (for example by deadlines or resource needs) or externally by the user. Its main problem is starvation: a low-priority process may wait indefinitely while higher-priority work keeps arriving. Aging solves starvation by gradually increasing the priority of waiting processes.

                A multilevel feedback queue uses several ready queues with different priorities and quantum sizes. A new process starts in the highest-priority queue; if it uses up its quantum without finishing, it is moved to a lower-priority queue. This approximates SJF for short jobs while still allowing long jobs to complete.

                Consider the following example. Three processes arrive at time 0 in the order P1, P2, P3 with CPU bursts of 8, 4 and 2 milliseconds.
                With FIFO or FCFS the average waiting time is (0 + 8 + 12) / 3 = 6.67 milliseconds.
                With SJF the execution order is P3, P2, P1 and the average waiting time is (0 + 2 + 6) / 3 = 2.67 milliseconds.
                With Round Robin and a time quantum of 2 milliseconds the order is P1, P2, P3, P1, P2, P1, P1, P1 and the average waiting time is 5 milliseconds.
                """;
        Files.writeString(VALID.resolve("CS305_Process_Scheduling_Notes.txt"), text, StandardCharsets.UTF_8);
    }

    // ------------------------------------------------------------------ Markdown
    private static void generateDataStructuresMarkdown() throws IOException {
        String md = """
                # Hash Tables and Hashing

                A hash table is a data structure that stores key-value pairs and supports average constant time insertion, lookup and deletion. It combines an array with a hash function: the hash function converts a key into an integer index in the array.

                ## Hash Functions

                A good hash function has three properties:

                - **Deterministic**: the same key always produces the same hash value.
                - **Uniform**: keys are spread evenly across the table to minimise collisions.
                - **Fast**: it should run in constant time so that hashing does not dominate the operation.

                A common example is polynomial rolling hashing for strings, which multiplies each character by a power of a base number and takes the result modulo the table size.

                ## Collision Resolution

                A collision occurs when two different keys hash to the same index. There are two main families of solutions:

                1. **Separate chaining** stores a linked list (or another small container) at every array slot; all keys that hash to the same slot are appended to that list.
                2. **Open addressing** stores all entries directly in the array. When a slot is occupied, the algorithm probes the next slot. Linear probing checks the next slot one by one and suffers from primary clustering. Quadratic probing uses steps of 1, 4, 9, 16 and so on to reduce clustering. Double hashing uses a second hash function to compute the probe step and gives the most even distribution of the three.

                Deleting an entry with open addressing requires a special deleted marker (tombstone) so that later lookups do not stop the probe sequence too early.

                ## Load Factor and Resizing

                The load factor is the number of stored entries divided by the number of slots, written as alpha = n / m. As alpha approaches 1 with open addressing, the number of probes grows sharply. To keep operations fast, the table is resized when alpha exceeds a threshold such as 0.75: a larger array is allocated and every existing key is rehashed into it. Rehashing costs O(n) time but happens rarely, so the average cost per operation stays O(1).

                ## Complexity Analysis

                The average time for insert, search and delete is O(1) when the hash function distributes keys well and the load factor is bounded. The worst case is O(n) when every key collides and all entries fall into one chain.

                ```java
                int index = Math.floorMod(key.hashCode(), capacity);
                ```

                ## Applications

                Hash tables are used in database hash indexes, in-memory caches, symbol tables of compilers, duplicate detection and set implementations. Java's HashMap and Python's dict are hash table implementations.

                ## Practice Questions

                1. Explain why linear probing causes primary clustering.
                2. What is the load factor and when should a hash table be resized?
                3. Compare separate chaining and open addressing for deletion.
                """;
        Files.writeString(VALID.resolve("DS310_Hashing_and_Hash_Tables.md"), md, StandardCharsets.UTF_8);
    }

    // ------------------------------------------------------------------ invalid edge-case files
    private static void generateInvalidSamples() throws IOException {
        // 1. Empty text file.
        Files.write(INVALID.resolve("empty.txt"), new byte[0]);

        // 2. Text that pretends to be a PDF (extension/content mismatch).
        Files.writeString(INVALID.resolve("fake_document.pdf"), "This is plain text, not a PDF.", StandardCharsets.UTF_8);

        // 3. Plain-text content with a .docx extension.
        Files.writeString(INVALID.resolve("fake_document.docx"), "This is plain text, not a Word document.", StandardCharsets.UTF_8);

        // 4. RTF file with an unsupported extension.
        Files.writeString(INVALID.resolve("unsupported_format.rtf"), "{\\rtf1\\ansi This is an RTF document.}", StandardCharsets.UTF_8);

        // 5. A valid PDF containing only a blank (image-only-like) page: no extractable text.
        try (PDDocument blank = new PDDocument()) {
            blank.addPage(new PDPage(PDRectangle.A4));
            blank.save(INVALID.resolve("blank_scanned_page.pdf").toFile());
        }

        // 6. A password-protected PDF: passes the %PDF- magic check but cannot be parsed without the password.
        try (PDDocument locked = new PDDocument()) {
            PDPage page = new PDPage(PDRectangle.A4);
            locked.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(locked, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(60, 700);
                cs.showText("Secret content behind a password.");
                cs.endText();
            }
            AccessPermission permission = new AccessPermission();
            StandardProtectionPolicy policy = new StandardProtectionPolicy("owner-secret", "user-secret", permission);
            policy.setEncryptionKeyLength(128);
            locked.protect(policy);
            locked.save(INVALID.resolve("password_protected.pdf").toFile());
        }

        System.out.println("Invalid sample files written.");
    }
}
