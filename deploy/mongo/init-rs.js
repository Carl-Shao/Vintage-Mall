// 初始化单节点副本集 rs0；user/goods 的 MongoTransactionManager 需要副本集。
const config = { _id: "rs0", members: [{ _id: 0, host: "mongo:27017" }] };

try {
  rs.status();
  print("replica set rs0 already initialized");
} catch (e) {
  print("initiating replica set rs0");
  rs.initiate(config);
}

for (let i = 0; i < 60; i++) {
  if (db.hello().isWritablePrimary) {
    print("mongo primary is ready");
    quit(0);
  }
  sleep(1000);
}

print("mongo primary was not ready within 60s");
quit(1);
