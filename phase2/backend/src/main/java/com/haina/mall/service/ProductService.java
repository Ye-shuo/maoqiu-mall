package com.haina.mall.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.haina.mall.mapper.*;
import com.haina.mall.model.*;
import com.haina.mall.vo.ProductSearchVo;
import com.haina.mall.vo.ProductVo;
import jakarta.annotation.Resource;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductMapper productMapper;
    private final ProductImageMapper productImageMapper;
    private final ProductFeatureMapper productFeatureMapper;
    private final ProductReviewMapper productReviewMapper;
    private final ProductSpecMapper productSpecMapper;

    @Resource(name = "redisTemplate")
    private ValueOperations<String,Map> valueOperations;

    private final RedisTemplate<String, Object> redisTemplate;

    public Map<String,Object> pageList(ProductSearchVo vo){

        // 缓存 key 必须覆盖全部筛选维度，否则宠物/阶段筛选会串数据
        String template = "product_%s_%s_%s_%s_%s_%s_%s_%s";
        String key = String.format(template,vo.getKeyword(),vo.getCategoryId(),vo.getBrandId(),vo.getStatus(),vo.getPetType(),vo.getLifeStage(),vo.getPage(),vo.getPageSize());
        Map map = valueOperations.get(key);
        if (map!=null&&!map.isEmpty()){
            System.out.println("34546854");
            return map;
        }

        LambdaQueryWrapper<Product> q = new LambdaQueryWrapper<>();
        if (vo.getKeyword()!=null){
            q.like(Product::getName,vo.getKeyword());
        }
        if (vo.getCategoryId()!=null){
            q.eq(Product::getCategoryId,vo.getCategoryId());
        }
        if (vo.getBrandId()!=null){
            q.eq(Product::getBrandId,vo.getBrandId());
        }
        if (vo.getStatus()!=null){
            q.eq(Product::getStatus,vo.getStatus());
        }
        if (vo.getPetType()!=null && !vo.getPetType().isBlank()){
            q.eq(Product::getPetType,vo.getPetType());
        }
        if (vo.getLifeStage()!=null && !vo.getLifeStage().isBlank()){
            q.eq(Product::getLifeStage,vo.getLifeStage());
        }
        q.orderByDesc(Product::getId);
        Page<Product> p = productMapper.selectPage(Page.of(vo.getPage(), vo.getPageSize()), q);
        Map m = Map.of(
                "list",p.getRecords(),
                "total",p.getTotal(),
                "page",p.getPages(),
                "pageSize",p.getSize()

        );

        //把查到的结果存入缓存
        valueOperations.set(key,m,1, TimeUnit.MINUTES);
        return m;
    }


    public ProductVo info(int id){
        LambdaQueryWrapper<Product> q = new LambdaQueryWrapper<>();
        q.eq(Product::getStatus,1);
        q.eq(Product::getId,id);

        Map<String,Object> m = new HashMap<>();
        m.put("product_id",id);
        List<ProductImage> images = productImageMapper.selectByMap(m);

        List<ProductSpec> specList = productSpecMapper.selectByMap(m);

        List<ProductFeature> features = productFeatureMapper.selectByMap(m);

        Product product = productMapper.selectOne(q);

        ProductVo productVo = new ProductVo();
        BeanUtils.copyProperties(product,productVo);
        productVo.setImages(images);
        productVo.setSpecs(specList);
        productVo.setFeatures(features);

        return productVo;
    }

    public Map<String,Object> reviews(int id,int page,int pageSize){
        LambdaQueryWrapper<ProductReview> q = new LambdaQueryWrapper<>();
        q.eq(ProductReview::getProductId,id);
        q.orderByDesc(ProductReview::getId);
        Page<ProductReview> p = productReviewMapper.selectPage(Page.of(page, pageSize), q);
        return Map.of(
                "list",p.getRecords(),
                "total",p.getTotal(),
                "page",p.getPages(),
                "pageSize",p.getSize()

        );
    }

    public void add(Product p) {
        productMapper.insert(p);
        clearCache();
    }

    public void delete(int id) {
        productMapper.deleteById(id);
        clearCache();
    }

    public void update(Product product, int id) {
        product.setId(id);
        productMapper.updateById(product);
        clearCache();
    }

    /** 商品增删改后清掉列表缓存，避免管理端改完前台仍看到旧价格 */
    private void clearCache() {
        try {
            Set<String> keys = redisTemplate.keys("product_*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception ignored) {
            // 缓存清理失败不影响主流程
        }
    }

    public List<ProductImage> image(int id){
        LambdaQueryWrapper<ProductImage> q = new LambdaQueryWrapper<>();
        q.eq(ProductImage::getProductId,id);
        q.orderByDesc(ProductImage::getSortOrder);
        return productImageMapper.selectList(q);

    }

    public void updateImage(int id, List<ProductImage> image) {
        //删除商品之前的图片
        LambdaQueryWrapper<ProductImage> q = new LambdaQueryWrapper<>();
        q.eq(ProductImage::getProductId,id);
        productImageMapper.delete(q);

        //给集合中每个图片对象的productId进行赋值
        List<ProductImage> list = image.stream().map(i -> {
            i.setProductId(id);
            return i;
        }).toList();
        productImageMapper.insert(list);
    }

    public List<ProductSpec> specList(int id) {
        LambdaQueryWrapper<ProductSpec> q = new LambdaQueryWrapper<>();
        q.eq(ProductSpec::getProductId, id);
        q.orderByDesc(ProductSpec::getSortOrder);
        return productSpecMapper.selectList(q);
    }

    public void updateSpec(int id, List<ProductSpec> specs) {
        //删除当前商品之前的图片
        LambdaQueryWrapper<ProductSpec> q = new LambdaQueryWrapper<>();
        q.eq(ProductSpec::getProductId, id);
        productSpecMapper.delete(q);

        //给集合中的每个图片对象的productId进行赋值
        List<ProductSpec> list = specs.stream().map(i -> {
            i.setProductId(id);
            return i;
        }).toList();
        productSpecMapper.insert(list);
    }

    public List<ProductFeature> features(int id) {
        LambdaQueryWrapper<ProductFeature> q = new LambdaQueryWrapper<>();
        q.eq(ProductFeature::getProductId, id);
        q.orderByDesc(ProductFeature::getSortOrder);
        return productFeatureMapper.selectList(q);
    }

    public void updateFeature(int id, List<ProductFeature> features) {
        //删除当前商品之前的图片
        LambdaQueryWrapper<ProductFeature> q = new LambdaQueryWrapper<>();
        q.eq(ProductFeature::getProductId, id);
        productFeatureMapper.delete(q);

        //给集合中的每个图片对象的productId进行赋值
        List<ProductFeature> list = features.stream().map(i -> {
            i.setProductId(id);
            return i;
        }).toList();
        productFeatureMapper.insert(list);
    }
}
