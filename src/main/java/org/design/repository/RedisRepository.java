package org.design.repository;


import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.DelayQueue;
import java.util.concurrent.Delayed;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

public class RedisRepository {


    static class Entry{
        String value;
        long expiryMillis;
        long version;

        Entry(String value, long expiryMillis, long version){
            this.value=value;
            this.expiryMillis=expiryMillis;
            this.version=version;
        }

        boolean isExpired(){
            return expiryMillis !=-1 && System.currentTimeMillis()>= expiryMillis;
        }

        static class ExpiringKey implements Delayed{
            String key;
            long expiryMillis;
            long version;

            ExpiringKey(String key, long expiryMillis, long version){
                this.key=key;
                this.expiryMillis=expiryMillis;
                this.version=version;
            }

            @Override
            public long getDelay(TimeUnit unit) {
                long delay = expiryMillis - System.currentTimeMillis();
                return unit.convert(delay, TimeUnit.MILLISECONDS);
            }

            @Override
            public int compareTo(Delayed o) {
                ExpiringKey otherKey = (ExpiringKey) o;

                return Long.compare(this.expiryMillis, otherKey.expiryMillis);
            }
        }

        static class keyValueStore {
            private final ConcurrentHashMap<String,Entry>store = new ConcurrentHashMap<>();
            private final DelayQueue<ExpiringKey> expiryQueue= new DelayQueue<>();
            private final AtomicLong versionGenerator = new AtomicLong(0);

            public keyValueStore(){
                startExpiryCleanup();
            }
            private void startExpiryCleanup(){
                Thread cleanerThread = new Thread(()->{
                    while(true){
                       try{
                           ExpiringKey expiringKey= expiryQueue.take();
                           store.computeIfPresent(expiringKey.key,(key,entry)->{
                               if(entry.version == expiringKey.version && entry.isExpired()){
                                   return null;
                               }
                               return entry;
                           });
                       }catch (InterruptedException e){
                           Thread.currentThread().interrupt();
                           break;
                       }

                    }
                });

                cleanerThread.setDaemon(true);
                cleanerThread.start();
            }
            public String SET(String key, String value){
                long version =versionGenerator.incrementAndGet();
                store.put(key, new Entry(value, -1 ,version));
                return "OK";
            }

            public String get(String key){
                Entry entry = store.get(key);
                if(entry == null){
                    return null;
                }
                if(entry.isExpired()){
                    store.remove(key,entry);
                    return null;
                }
                return entry.value;
            }

            public int DEL(String key){
                Entry entry = store.get(key);
                if(entry == null){
                    return 0;
                }
                store.remove(key);
                return 1;
            }

            public int EXPIRE(String key,long seconds){
                Entry oldEntry = store.get(key);

                if(oldEntry==null || oldEntry.isExpired()){
                    store.remove(key);
                    return 0;
                }
                long expiryTime= System.currentTimeMillis() + seconds*1000;
                long version = versionGenerator.incrementAndGet();

                Entry newEntry = new Entry(oldEntry.value,expiryTime,version);

                store.put(key,newEntry);

                expiryQueue.offer(new ExpiringKey(key,expiryTime,version));
                return 1;
            }
            public long TTL(String key){
                Entry entry= store.get(key);

                if(entry==null){
                    return -2;
                }
                if(entry.expiryMillis == -1){
                    return -1;
                }
                long remainingMillis=entry.expiryMillis-System.currentTimeMillis();
                return Math.max(0,remainingMillis/1000);
            }

            public long decr(String key){
                Entry result= store.compute(key,(k,oldEntry)->{
                    if(oldEntry==null || oldEntry.isExpired()){
                        throw new RuntimeException("Key does not exists!!");
                    }
                    try{
                        long current = Long.parseLong(oldEntry.value);
                        long version = versionGenerator.incrementAndGet();
                        return new Entry(String.valueOf(current-1),oldEntry.expiryMillis,version);

                    } catch (Exception e) {
                        throw new RuntimeException("Value is not an integer");
                    }
                });
                return Long.parseLong(result.value);
            }

            public long incr(String key){
                Entry result= store.compute(key,(k,oldEntry)->{
                    if(oldEntry==null || oldEntry.isExpired()){
                        long version= versionGenerator.incrementAndGet();
                        return new Entry("1",-1,version);
                    }
                    try{
                        long current = Long.parseLong(oldEntry.value);
                        long version = versionGenerator.incrementAndGet();
                        return new Entry(String.valueOf(current+1),oldEntry.expiryMillis,version);

                    } catch (Exception e) {
                        throw new RuntimeException("Value is not an integer");
                    }
                });

                return Long.parseLong(result.value);
            }

            public List<String> ALLKEYS(){
                List<String> keys= new ArrayList<>();
                for(String key:store.keySet()){
                    Entry entry = store.get(key);
                    if(entry == null)continue;
                    if(entry.isExpired()){
                        store.remove(key,entry);
                    }
                    else{
                        keys.add(key);
                    }
                }
                return keys;
            }

            public String FLUSHALL(){
                store.clear();
                expiryQueue.clear();
                return "OK";
            }

        }


    }

}
