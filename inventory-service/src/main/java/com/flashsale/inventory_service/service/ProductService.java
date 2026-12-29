package com.flashsale.inventory_service.service;

import com.flashsale.inventory_service.exception.OutOfStockException;
import com.flashsale.inventory_service.model.Product;
import com.flashsale.inventory_service.repository.ProductRepository;
import org.redisson.api.RAtomicLong;
import org.redisson.api.RBucket;
import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.concurrent.TimeUnit;

@Service
public class ProductService {
    private final ProductRepository productRepository;
    private final RedissonClient redissonClient;
    public ProductService(ProductRepository productRepository,RedissonClient redissonClient){
        this.productRepository=productRepository;
        this.redissonClient=redissonClient;
    }
    public Product getProductById(Long id){
        return productRepository.findById(id).orElseThrow(()->new RuntimeException("No product found"));
    }
   public Integer checkStock(Long productId){
       RAtomicLong stockCounter=redissonClient.getAtomicLong(
               "stock:product:"+productId);
       if(!stockCounter.isExists()){
           Product product=getProductById(productId);
           stockCounter.set(product.getStock());
           return product.getStock();
       }
       return (int) stockCounter.get();
   }
   public boolean reserveStock(Long productId,Integer quantity){
       if(quantity==null || quantity<=0){
           throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Quantity must be positive");
       }
       String lockKey="product:Stock"+productId;
       RLock lock=redissonClient.getLock(lockKey);
       try{
           boolean isAcquired=lock.tryLock(5,10, TimeUnit.SECONDS);
           if(!isAcquired){
              throw new RuntimeException("Couldn't acquire lock"+productId);
           }
           Integer currentStock=checkStock(productId);
           if(currentStock<quantity){
               throw new OutOfStockException("Insufficient stock in Redis"+productId);
           }
           RAtomicLong stockCounter = redissonClient.getAtomicLong("stock:product:" + productId);
           stockCounter.addAndGet(-quantity);
           return true;
       }catch(InterruptedException e){
           Thread.currentThread().interrupt();
           throw new RuntimeException(e);
       }finally{
           if(lock.isHeldByCurrentThread()){
               lock.unlock();
           }
       }
   }
    public Product createProduct(Product product) {
        Product savedProduct = productRepository.save(product);
        RAtomicLong stockCounter = redissonClient.getAtomicLong("stock:product:" + savedProduct.getId());
        stockCounter.set(savedProduct.getStock());

        return savedProduct;
    }
    public java.util.List<Product> getAllProducts() {
        return productRepository.findAll();
    }
}
