package com.bunon.service;

import com.bunon.model.*;
import com.bunon.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** F10: the shopping cart. Problems are reported with IllegalArgumentException(message); controllers show the message. */
@Service
public class CartService {

    public static final int MAX_QUANTITY = 100;

    private final CartRepository cartRepository;
    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final QuoteRepository quoteRepository;
    private final CustomRequestRepository requestRepository;

    public CartService(CartRepository cartRepository, UserRepository userRepository,
                       ProductRepository productRepository, QuoteRepository quoteRepository,
                       CustomRequestRepository requestRepository) {
        this.cartRepository = cartRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.quoteRepository = quoteRepository;
        this.requestRepository = requestRepository;
    }

    @Transactional
    public Cart cartFor(String email) {
        User user = userRepository.findByEmail(email).orElseThrow();
        return cartRepository.findByCustomerId(user.getId()).orElseGet(() -> cartRepository.save(new Cart(user)));
    }

    @Transactional
    public void addProduct(String email, Long productId, int quantity) {
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new IllegalArgumentException("Quantity must be between 1 and " + MAX_QUANTITY + ".");
        }
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("We could not find that product."));
        if (product.getWeaver() == null) {
            throw new IllegalArgumentException("This product cannot be ordered right now.");
        }
        Cart cart = cartFor(email);
        CartItem existing = cart.findProduct(productId);
        int wanted = quantity + (existing == null ? 0 : existing.getQuantity());
        checkStock(product, wanted);
        if (existing == null) {
            cart.getItems().add(new CartItem(cart, product, quantity));
        } else {
            existing.setQuantity(wanted);
            existing.setUnitPrice(product.getPrice());
        }
        cartRepository.save(cart);
    }

    @Transactional
    public void setQuantity(String email, Long itemId, int quantity) {
        Cart cart = cartFor(email);
        CartItem item = cart.findItem(itemId);
        if (item == null) {
            throw new IllegalArgumentException("That item is not in your cart.");
        }
        if (item.isCustom()) {
            throw new IllegalArgumentException("The quantity of a custom order is fixed by your request.");
        }
        if (quantity < 1 || quantity > MAX_QUANTITY) {
            throw new IllegalArgumentException("Quantity must be between 1 and " + MAX_QUANTITY + ".");
        }
        checkStock(item.getProduct(), quantity);
        item.setQuantity(quantity);
        cartRepository.save(cart);
    }

    @Transactional
    public void remove(String email, Long itemId) {
        Cart cart = cartFor(email);
        CartItem item = cart.findItem(itemId);
        if (item == null) {
            throw new IllegalArgumentException("That item is not in your cart.");
        }
        if (item.isCustom()) {
            Quote quote = item.getQuote();
            quote.setStatus(Quote.SENT);
            quote.getRequest().setStatus(CustomRequest.OPEN);
            quoteRepository.save(quote);
            requestRepository.save(quote.getRequest());
        }
        cart.getItems().remove(item);
        cartRepository.save(cart);
    }

    @Transactional
    public void addQuote(String email, Quote quote) {
        Cart cart = cartFor(email);
        cart.getItems().add(new CartItem(cart, quote));
        cartRepository.save(cart);
    }

    private void checkStock(Product product, int wanted) {
        if (product.isPreorder()) {
            return;
        }
        if (product.getStockQty() <= 0) {
            throw new IllegalArgumentException(product.getTitle() + " is sold out.");
        }
        if (wanted > product.getStockQty()) {
            throw new IllegalArgumentException("Only " + product.getStockQty() + " of " + product.getTitle() + " in stock.");
        }
    }
}
