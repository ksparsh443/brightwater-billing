package example.brightwater.services;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.Writer;
import java.time.YearMonth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;

/**
 * Business tier: the monthly invoice run. A database lock (ShedLock) makes sure only one server runs it, and the
 * unique key on (customer_id, period) makes a repeated run harmless.
 */
@Component
public class NightlyInvoiceJob {

    private static final Logger LOG = LoggerFactory.getLogger(NightlyInvoiceJob.class);

    private final InvoiceService invoices;
    private final String outputDir;

    public NightlyInvoiceJob(InvoiceService invoices,
            @Value("${invoices.output-dir:/var/brightwater/invoices}") String outputDir) {
        this.invoices = invoices;
        this.outputDir = outputDir;
    }

    @Scheduled(cron = "0 0 1 1 * *")
    @SchedulerLock(name = "nightly-invoice-run", lockAtMostFor = "PT2H", lockAtLeastFor = "PT5M")
    public void run() {
        String period = YearMonth.now().minusMonths(1).toString();
        int created = invoices.createFor(period);
        LOG.info("{} invoices created for {}", created, period);
        try (Writer out = new FileWriter(new File(outputDir, "run-" + period + ".txt"))) {
            out.write(created + " invoices created for " + period + "\n");
        } catch (IOException e) {
            LOG.warn("Could not write the run summary to {}", outputDir, e);
        }
    }
}
