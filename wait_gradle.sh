while ps aux | grep -v grep | grep -q "gradle :app:compileDebugKotlin"; do
  sleep 1
done
