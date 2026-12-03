while ps aux | grep -v grep | grep -q "gradle :app:assembleDebug"; do
  sleep 1
done
