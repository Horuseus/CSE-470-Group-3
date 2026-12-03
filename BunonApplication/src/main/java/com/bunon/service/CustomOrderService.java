package com.bunon.service;

import com.bunon.model.CustomRequest;
import com.bunon.model.Quote;
import com.bunon.model.User;
import com.bunon.model.Weaver;
import com.bunon.repository.CustomRequestRepository;
import com.bunon.repository.QuoteRepository;
import com.bunon.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

/** F7 (custom requests) and F6 (quotes). Problems are reported with IllegalArgumentException(message). */
@Service
public class CustomOrderService {

    private final CustomRequestRepository requestRepository;
    private final QuoteRepository quoteRepository;
    private final UserRepository userRepository;
    private final MatchingService matchingService;
    private final CartService cartService;

    public CustomOrderService(CustomRequestRepository requestRepository, QuoteRepository quoteRepository,
                              UserRepository userRepository, MatchingService matchingService,
                              CartService cartService) {
        this.requestRepository = requestRepository;
        this.quoteRepository = quoteRepository;
        this.userRepository = userRepository;
        this.matchingService = matchingService;
        this.cartService = cartService;
    }

    @Transactional
    public CustomRequest create(String email, String title, String description, String category, String weaveType,
                                String color, String material, Integer quantity, Double budget,
                                LocalDate requiredBy, String region) {
        String cleanTitle = clean(title);
        String cleanDescription = clean(description);
        String cleanWeave = clean(weaveType);
        String cleanColor = clean(color);
        String cleanMaterial = clean(material);
        if (cleanTitle.isEmpty() || cleanTitle.length() > 120) {
            throw new IllegalArgumentException("Please give your request a short name (up to 120 characters).");
        }
        if (cleanDescription.length() < 10 || cleanDescription.length() > 1000) {
            throw new IllegalArgumentException("Please describe the design in 10 to 1000 characters.");
        }
        if (category == null || !CustomRequest.CATEGORIES.contains(category)) {
            throw new IllegalArgumentException("Please choose what kind of product you want.");
        }
        if (cleanWeave.isEmpty() || cleanWeave.length() > 60) {
            throw new IllegalArgumentException("Please enter the weave or style, for example Jamdani or Khadi.");
        }
        if (cleanColor.isEmpty() || cleanColor.length() > 60) {
            throw new IllegalArgumentException("Please enter the colour you want.");
        }
        if (cleanMaterial.isEmpty() || cleanMaterial.length() > 60) {
            throw new IllegalArgumentException("Please enter the material you want.");
        }
        if (quantity == null || quantity < 1 || quantity > 500) {
            throw new IllegalArgumentException("Quantity must be between 1 and 500.");
        }
        if (budget == null || budget <= 0 || budget > 100000000) {
            throw new IllegalArgumentException("Please enter your total budget in Taka.");
        }
        if (requiredBy == null || !requiredBy.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("The required delivery date must be after today.");
        }
        User customer = userRepository.findByEmail(email).orElseThrow();
        return requestRepository.save(new CustomRequest(customer, cleanTitle, cleanDescription, category,
                cleanWeave, cleanColor, cleanMaterial, quantity, budget, requiredBy, clean(region)));
    }

    public CustomRequest ownedRequest(String email, Long id) {
        CustomRequest request = requestRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("We could not find that request."));
        if (!request.getCustomer().getEmail().equalsIgnoreCase(email)) {
            throw new AccessDeniedException("This request belongs to another customer.");
        }
        return request;
    }

    @Transactional
    public void cancel(String email, Long id) {
        CustomRequest request = ownedRequest(email, id);
        if (!request.isOpen()) {
            throw new IllegalArgumentException("Only requests that are open for quotes can be cancelled.");
        }
        request.setStatus(CustomRequest.CANCELLED);
        for (Quote quote : request.getQuotes()) {
            quote.setStatus(Quote.DECLINED);
        }
        requestRepository.save(request);
    }

    @Transactional
    public Quote sendQuote(Weaver weaver, Long requestId, Double unitPrice, Integer days, String message) {
        CustomRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new IllegalArgumentException("We could not find that request."));
        if (!request.isOpen()) {
            throw new IllegalArgumentException("This request is no longer open for quotes.");
        }
        Quote existing = quoteRepository.findByRequestIdAndWeaverId(requestId, weaver.getId()).orElse(null);
        if (existing == null && matchingService.evaluate(request, weaver) == null) {
            throw new IllegalArgumentException("This request does not match your looms or specialization.");
        }
        if (unitPrice == null || unitPrice <= 0 || unitPrice > 10000000) {
            throw new IllegalArgumentException("Please enter a price per piece in Taka.");
        }
        if (days == null || days < 1 || days > 365) {
            throw new IllegalArgumentException("Delivery time must be between 1 and 365 days.");
        }
        String text = clean(message);
        if (text.length() > 500) {
            throw new IllegalArgumentException("Please keep the message under 500 characters.");
        }
        if (existing == null) {
            return quoteRepository.save(new Quote(request, weaver, unitPrice, days, text));
        }
        existing.update(unitPrice, days, text);
        return quoteRepository.save(existing);
    }

    @Transactional
    public void acceptQuote(String email, Long requestId, Long quoteId) {
        CustomRequest request = ownedRequest(email, requestId);
        if (!request.isOpen()) {
            throw new IllegalArgumentException("You have already chosen a quote for this request.");
        }
        Quote quote = quoteRepository.findById(quoteId)
                .orElseThrow(() -> new IllegalArgumentException("We could not find that quote."));
        if (!quote.getRequest().getId().equals(request.getId()) || !Quote.SENT.equals(quote.getStatus())) {
            throw new IllegalArgumentException("That quote cannot be accepted.");
        }
        quote.setStatus(Quote.ACCEPTED);
        request.setStatus(CustomRequest.IN_CART);
        quoteRepository.save(quote);
        requestRepository.save(request);
        cartService.addQuote(email, quote);
    }

    /** Open requests that suit this weaver and have no quote from them yet. */
    public int newRequestCount(Weaver weaver) {
        int count = 0;
        for (CustomRequest request : requestRepository.findByStatusOrderByRequiredByAsc(CustomRequest.OPEN)) {
            if (quoteRepository.findByRequestIdAndWeaverId(request.getId(), weaver.getId()).isEmpty()
                    && matchingService.evaluate(request, weaver) != null) {
                count++;
            }
        }
        return count;
    }

    private String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
