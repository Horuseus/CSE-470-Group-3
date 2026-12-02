package com.bunon.service;

import com.bunon.model.GroupBuyPledge;
import com.bunon.model.GroupBuyRequest;
import com.bunon.model.Material;
import com.bunon.model.MaterialPrice;
import com.bunon.model.Weaver;
import com.bunon.repository.GroupBuyRequestRepository;
import com.bunon.repository.MaterialPriceRepository;
import com.bunon.repository.MaterialRepository;
import com.bunon.repository.WeaverRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

/** Demo data for F11 and F13: four materials with price history (two recent drops) and one open group buy. */
@Component
public class MaterialDemoData {

    private final MaterialRepository materialRepository;
    private final MaterialPriceRepository priceRepository;
    private final GroupBuyRequestRepository requestRepository;
    private final WeaverRepository weaverRepository;

    public MaterialDemoData(MaterialRepository materialRepository, MaterialPriceRepository priceRepository,
                            GroupBuyRequestRepository requestRepository, WeaverRepository weaverRepository) {
        this.materialRepository = materialRepository;
        this.priceRepository = priceRepository;
        this.requestRepository = requestRepository;
        this.weaverRepository = weaverRepository;
    }

    public void seed() {
        if (materialRepository.count() > 0) {
            return;
        }
        Weaver coop = weaverRepository.findByUserEmail("coop@bunon.test").orElse(null);

        Material cotton = materialRepository.save(new Material("Cotton yarn 40s", "YARN", "kg"));
        prices(cotton, coop, "Tangail Yarn Mart", new int[]{75, 60, 45, 30, 14, 3}, new double[]{540, 552, 548, 560, 556, 505});

        Material silk = materialRepository.save(new Material("Mulberry silk yarn", "YARN", "kg"));
        prices(silk, coop, "Rajshahi Silk Traders", new int[]{40, 20, 8, 2}, new double[]{3400, 3450, 3500, 3700});

        Material indigo = materialRepository.save(new Material("Natural indigo dye", "DYE", "kg"));
        prices(indigo, coop, "Dhaka Dye House", new int[]{50, 28, 10, 1}, new double[]{1250, 1240, 1255, 1245});

        Material madder = materialRepository.save(new Material("Madder red dye", "DYE", "kg"));
        prices(madder, coop, "Dhaka Dye House", new int[]{21, 4}, new double[]{900, 810});

        if (coop != null) {
            GroupBuyRequest request = new GroupBuyRequest(indigo, coop, 50, 1180, "Dhaka Dye House",
                    LocalDate.now().plusDays(10), "Five 10 kg sacks, delivered to the Sirajganj cooperative.");
            request.getPledges().add(new GroupBuyPledge(request, coop, 12));
            requestRepository.save(request);
        }
    }

    private void prices(Material material, Weaver by, String supplier, int[] daysAgo, double[] price) {
        for (int i = 0; i < daysAgo.length; i++) {
            priceRepository.save(new MaterialPrice(material, price[i], supplier, LocalDate.now().minusDays(daysAgo[i]), by));
        }
    }
}
