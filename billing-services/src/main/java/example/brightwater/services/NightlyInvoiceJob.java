package example.brightwater.services;

import java.io.File;
import java.io.FileWriter;
import java.time.YearMonth;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Business tier: the monthly invoice run. It starts on every server at 01:00, so with two servers every customer gets
 * two invoices, and the summary file is written to the local disk of whichever server ran.
 */
@Component
public class NightlyInvoiceJob {

    private static final String OUTPUT_DIR = "/var/brightwater/invoices";

    private final InvoiceService invoices;

    public NightlyInvoiceJob(InvoiceService invoices) {
        this.invoices = invoices;
    }

    @Scheduled(cron = "0 0 1 1 * *")
    public void run() throws Exception {
        String period = YearMonth.now().minusMonths(1).toString();
        int created = invoices.createFor(period);
        FileWriter out = new FileWriter(new File(OUTPUT_DIR, "run-" + period + ".txt"));
        out.write(created + " invoices created for " + period + "\n");
        out.close();
    }
}
