import { createContext, useCallback, useContext, useEffect, useMemo, useState } from 'react';
import { cartApi } from '../api/services';
import { useAuth } from './AuthContext';

const EMPTY_CART = {
  items: [],
  totalItems: 0,
  totalAmount: 0,
  currency: 'USD'
};

const CartContext = createContext(null);

export function CartProvider({ children }) {
  const { isAuthenticated } = useAuth();
  const [cart, setCart] = useState(EMPTY_CART);
  const [isLoading, setIsLoading] = useState(false);

  const refreshCart = useCallback(async () => {
    if (!isAuthenticated) {
      setCart(EMPTY_CART);
      return EMPTY_CART;
    }

    setIsLoading(true);
    try {
      const response = await cartApi.get();
      setCart(response);
      return response;
    } finally {
      setIsLoading(false);
    }
  }, [isAuthenticated]);

  const addToCart = useCallback(
    async (variantId, quantity) => {
      const response = await cartApi.addItem({ variantId, quantity });
      setCart(response);
      return response;
    },
    []
  );

  const updateQuantity = useCallback(async (variantId, quantity) => {
    const response = await cartApi.updateItem(variantId, { quantity });
    setCart(response);
    return response;
  }, []);

  const removeItem = useCallback(async (variantId) => {
    const response = await cartApi.removeItem(variantId);
    setCart(response);
    return response;
  }, []);

  const clearCart = useCallback(async () => {
    await cartApi.clear();
    setCart(EMPTY_CART);
  }, []);

  useEffect(() => {
    refreshCart().catch(() => {
      setCart(EMPTY_CART);
    });
  }, [refreshCart]);

  const value = useMemo(
    () => ({
      cart,
      isLoading,
      refreshCart,
      addToCart,
      updateQuantity,
      removeItem,
      clearCart
    }),
    [cart, isLoading, refreshCart, addToCart, updateQuantity, removeItem, clearCart]
  );

  return <CartContext.Provider value={value}>{children}</CartContext.Provider>;
}

export function useCart() {
  const context = useContext(CartContext);
  if (!context) {
    throw new Error('useCart must be used within CartProvider');
  }
  return context;
}
