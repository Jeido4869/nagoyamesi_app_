package com.example.nagoyameshi.service;

import java.util.List;

import jakarta.annotation.PostConstruct;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.example.nagoyameshi.entity.User;
import com.stripe.Stripe;
import com.stripe.exception.StripeException;
import com.stripe.model.Customer;
import com.stripe.model.PaymentMethod;
import com.stripe.model.Subscription;
import com.stripe.param.CustomerCreateParams;
import com.stripe.param.CustomerUpdateParams;
import com.stripe.param.PaymentMethodAttachParams;
import com.stripe.param.SubscriptionCreateParams;
import com.stripe.param.SubscriptionListParams;

@Service // Springのサービスクラスとして管理されることを示すアノテーション
public class StripeService {

    @Value("${stripe.api-key}") // application.propertiesからStripe APIキーを注入
    private String stripeApiKey;

    @PostConstruct // Beanの初期化後に呼ばれる
    public void init() {
        // StripeライブラリにAPIキーを設定（以降のStripe呼び出しで使用される）
        Stripe.apiKey = stripeApiKey;
    }
    
    /**
     * ユーザー情報を元にStripe上で顧客を新規作成
     * @param user ユーザーエンティティ（名前・メールを利用）
     * @return 作成されたCustomerオブジェクト
     */
    public Customer createCustomer(User user) throws StripeException {
        // 顧客作成用パラメータを設定
        CustomerCreateParams customerCreateParams = CustomerCreateParams.builder()
                .setName(user.getName())   // 顧客名にユーザー名を設定
                .setEmail(user.getEmail()) // 顧客メールアドレスを設定
                .build();
        // Stripeにリクエストして顧客を作成
        return Customer.create(customerCreateParams);
    }
    
    /**
     * 支払い方法を特定の顧客に紐付ける
     * @param paymentId 支払い方法ID（PaymentMethodのID）
     * @param customerId 顧客ID（CustomerのID）
     */
    public void attachPaymentMethodToCustomer(String paymentId, String customerId) throws StripeException {
        // 紐付け用パラメータを作成
        PaymentMethodAttachParams paymentMethodAttachParams = PaymentMethodAttachParams.builder()
                .setCustomer(customerId) // 顧客IDを設定
                .build();
        // 支払い方法を取得
        PaymentMethod paymentMethod = PaymentMethod.retrieve(paymentId);
        // 顧客に紐付け
        paymentMethod.attach(paymentMethodAttachParams);
    }
    
    /**
     * 顧客のデフォルト支払い方法を設定する
     * @param paymentId 支払い方法ID
     * @param customerId 顧客ID
     */
    public void setDefaultPaymentMethod(String paymentId, String customerId) throws StripeException {
        // 顧客の請求設定を更新するためのパラメータを作成
        CustomerUpdateParams customerUpdateParams = CustomerUpdateParams.builder()
                .setInvoiceSettings(
                        CustomerUpdateParams.InvoiceSettings.builder()
                            .setDefaultPaymentMethod(paymentId) // デフォルト支払い方法を設定
                            .build()
                 )
                .build();
        // 顧客情報を取得
        Customer customer = Customer.retrieve(customerId);
        // 顧客の設定を更新
        customer.update(customerUpdateParams);
    }

    /**
     * 顧客に新しいサブスクリプションを作成する
     * @param customerId 顧客ID
     * @param priceId StripeのPrice ID（料金プラン）
     * @return 作成されたSubscriptionオブジェクト
     */
    public Subscription createSubscription(String customerId, String priceId) throws StripeException {
        // サブスクリプション作成用パラメータを設定
        SubscriptionCreateParams subscriptionCreateParams = SubscriptionCreateParams.builder()
                .setCustomer(customerId) // 顧客IDを指定
                .addItem(SubscriptionCreateParams.Item.builder()
                        .setPrice(priceId) // 料金プランを指定
                        .build())
                .build();
        // Stripeにリクエストしてサブスクリプションを作成
        return Subscription.create(subscriptionCreateParams);
    }
    
    /**
     * 顧客のデフォルト支払い方法を取得する
     * @param customerId 顧客ID
     * @return デフォルトPaymentMethodオブジェクト
     */
    public PaymentMethod getDefaultPaymentMethod(String customerId) throws StripeException {
        // 顧客情報を取得
        Customer customer = Customer.retrieve(customerId);
        // デフォルト支払い方法IDを取得
        String defaultPaymentMethod = customer.getInvoiceSettings().getDefaultPaymentMethod();
        // 支払い方法を取得して返す
        return PaymentMethod.retrieve(defaultPaymentMethod);
    }
    
    /**
     * 顧客のデフォルト支払い方法IDを取得する（旧API互換用）
     * @param customerId 顧客ID
     * @return デフォルトPaymentMethodオブジェクト
     */
    public String getDefaultPaymentMethodId(String customerId) throws StripeException {
        // 顧客情報を取得
        Customer customer = Customer.retrieve(customerId);
        // デフォルトソースからPaymentMethodを取得
        return customer.getInvoiceSettings().getDefaultPaymentMethod();
    }
    
    /**
     * 支払い方法を顧客から解除する
     * @param paymentId 支払い方法ID
     */
    public void detachPaymentMethodFromCustomer(String paymentId) throws StripeException {
        // 支払い方法を取得
        PaymentMethod paymentMethod = PaymentMethod.retrieve(paymentId);
        // 顧客から支払い方法を解除
        paymentMethod.detach();
    }
    
    /**
     * 顧客が持つ全サブスクリプションを取得する
     * @param customerId 顧客ID
     * @return サブスクリプションリスト
     */
    public List<Subscription> getSubscriptions(String customerId) throws StripeException {
        // サブスクリプション取得用パラメータを作成
        SubscriptionListParams subscriptionListParams = SubscriptionListParams.builder()
                .setCustomer(customerId) // 顧客IDを指定
                .build();
        // サブスクリプションリストを取得し、そのデータ部分を返す
        return Subscription.list(subscriptionListParams).getData();
    }
    
    /**
     * 指定されたサブスクリプションをすべてキャンセルする
     * @param subscriptionLists キャンセル対象のサブスクリプションリスト
     */
    public void cancelSubscriptions(List<Subscription> subscriptionLists) throws StripeException {
        // リスト内の各サブスクリプションを順にキャンセル
        for (Subscription subscription : subscriptionLists) {
            subscription.cancel();
        }
    }
    
}
